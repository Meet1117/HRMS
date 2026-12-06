package com.meetech.hrms.common.security;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.CompositeLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfLogoutHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Component;

/**
 * Starts and ends the HTTP session for a user the auth service has already verified.
 *
 * <p>On sign-in: the session id changes (session-fixation protection), the CSRF token is rotated,
 * the session is registered (so it can be expired later) and the SecurityContext is saved in the
 * session. On sign-out: the session is invalidated and the CSRF token cleared.
 */
@Component
@RequiredArgsConstructor
public class SessionLoginHandler {

    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final SecurityContextRepository securityContextRepository;
    private final CsrfTokenRepository csrfTokenRepository;

    public void signIn(CurrentUser user, HttpServletRequest request, HttpServletResponse response) {
        // No authorities yet – roles & permissions arrive in Step 2.
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(user, null, List.of());
        sessionAuthenticationStrategy.onAuthentication(authentication, request, response);
        issueNewCsrfToken(request);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

    /**
     * The CSRF strategy clears the old token but creates the new one lazily; reading it now makes
     * the login response itself carry the new {@code XSRF-TOKEN} cookie.
     */
    private static void issueNewCsrfToken(HttpServletRequest request) {
        if (request.getAttribute(CsrfToken.class.getName()) instanceof CsrfToken csrfToken) {
            csrfToken.getToken();
        }
    }

    public void signOut(HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        new CompositeLogoutHandler(new CsrfLogoutHandler(csrfTokenRepository), new SecurityContextLogoutHandler())
                .logout(request, response, authentication);
    }
}
