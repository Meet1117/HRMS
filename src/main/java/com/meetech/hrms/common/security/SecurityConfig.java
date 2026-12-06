package com.meetech.hrms.common.security;

import java.util.List;

import com.meetech.hrms.common.web.PageRoutes;

import lombok.RequiredArgsConstructor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.RegisterSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.DelegatingSecurityContextRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * Session-based security (Step 1).
 *
 * <ul>
 *   <li>Static assets, the sign-in pages, the health check, Swagger (dev only) and the public auth
 *       endpoints are open; every other URL – app pages and all of {@code /api/**} – needs a
 *       logged-in session. Opening a page without one redirects to {@code /login}.</li>
 *   <li>Login is a JSON endpoint ({@code POST /api/v1/auth/login}) handled by AuthController +
 *       {@link SessionLoginHandler}; Spring's form login and default {@code /logout} are off.</li>
 *   <li>CSRF stays ON. The token travels in the {@code XSRF-TOKEN} cookie (readable by JS) and
 *       {@code api.js} echoes it in the {@code X-XSRF-TOKEN} header. It is rotated on login.</li>
 *   <li>Sessions are registered so a password change/reset can sign the user out elsewhere.</li>
 * </ul>
 * Every request gets the user's current permissions as authorities ({@link PermissionLoadingFilter}),
 * which endpoints check with {@code @PreAuthorize("hasAuthority('<module>.<action>')")}.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    /** Infrastructure endpoints anyone may call. Pages and static assets: see {@link PageRoutes}. */
    private static final String[] PUBLIC_PATHS = {
        "/actuator/health", "/actuator/health/**",
        // Swagger: these paths only exist when springdoc is enabled (dev profile)
        "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
        "/error",
    };

    private static final String[] PUBLIC_API_POSTS = {
        "/api/v1/auth/login", "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password",
    };

    /** Only our own origin may load scripts, styles, fonts and images. No inline JS/CSS. */
    private static final String CONTENT_SECURITY_POLICY = String.join("; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self'",
            "img-src 'self' data:",
            "font-src 'self'",
            "connect-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    private final SecurityErrorWriter securityErrorWriter;

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CsrfTokenRepository csrfTokenRepository,
            SecurityContextRepository securityContextRepository,
            SessionRegistry sessionRegistry,
            UserPermissionsProvider userPermissionsProvider) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PageRoutes.PUBLIC_PAGES).permitAll()
                .requestMatchers(PageRoutes.STATIC_RESOURCES).permitAll()
                .requestMatchers(PageRoutes.LEGACY_PAGES.keySet().toArray(String[]::new)).permitAll()
                .requestMatchers(PUBLIC_PATHS).permitAll()
                .requestMatchers(HttpMethod.POST, PUBLIC_API_POSTS).permitAll()
                .anyRequest().authenticated())
            .csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokenRepository))
            .securityContext(context -> context.securityContextRepository(securityContextRepository))
            .sessionManagement(session -> session
                .sessionFixation(fixation -> fixation.changeSessionId())
                .maximumSessions(-1)                       // unlimited, but tracked in the registry
                .sessionRegistry(sessionRegistry)
                .expiredSessionStrategy(securityErrorWriter))
            // api.js handles "return to page after login" (?redirect=), so don't create a session
            // just to remember the failed request of an anonymous caller.
            .requestCache(cache -> cache.disable())
            .logout(logout -> logout.disable())             // POST /api/v1/auth/logout instead
            .headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                .frameOptions(frame -> frame.deny())
                .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)))
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint(securityErrorWriter)
                .accessDeniedHandler(securityErrorWriter))
            .addFilterBefore(new PasswordChangeRequiredFilter(securityErrorWriter), AuthorizationFilter.class)
            .addFilterBefore(new PermissionLoadingFilter(userPermissionsProvider), PasswordChangeRequiredFilter.class);
        return http.build();
    }

    /** BCrypt (strength 10), stored with a {bcrypt} prefix so the algorithm can be upgraded later. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** Shared by the CSRF filter and the login handler, so login can rotate the token. */
    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new DelegatingSecurityContextRepository(
                new RequestAttributeSecurityContextRepository(), new HttpSessionSecurityContextRepository());
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Keeps the session registry in sync when sessions time out or change id. */
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    /** What happens on login: new session id → new CSRF token → session registered. */
    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy(
            CsrfTokenRepository csrfTokenRepository, SessionRegistry sessionRegistry) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(),
                new CsrfAuthenticationStrategy(csrfTokenRepository),
                new RegisterSessionAuthenticationStrategy(sessionRegistry)));
    }
}
