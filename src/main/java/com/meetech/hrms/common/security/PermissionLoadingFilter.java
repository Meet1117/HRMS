package com.meetech.hrms.common.security;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives the signed-in user their <i>current</i> permissions on every request, so a change on the
 * Roles screen applies on the user's next click – no need to sign in again. Permissions become
 * authorities ({@code leave.approve}, {@code ROLE_HR}) for {@code @PreAuthorize}. The lookup is
 * cached and the cache is cleared whenever roles or role permissions change.
 *
 * <p>The session keeps only the user identity; authorities are never stored there.
 * Not a {@code @Component}: added to the security filter chain only (see SecurityConfig).
 */
public class PermissionLoadingFilter extends OncePerRequestFilter {

    private final UserPermissionsProvider permissionsProvider;

    public PermissionLoadingFilter(UserPermissionsProvider permissionsProvider) {
        this.permissionsProvider = permissionsProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CurrentUser user) {
            UserPermissions permissions = permissionsProvider.load(user.id());
            UsernamePasswordAuthenticationToken withAuthorities =
                    UsernamePasswordAuthenticationToken.authenticated(user, null, authoritiesOf(permissions));
            withAuthorities.setDetails(permissions);
            // A fresh context for this request only – the session's copy is left untouched
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(withAuthorities);
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }

    private static List<GrantedAuthority> authoritiesOf(UserPermissions permissions) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        permissions.permissions().forEach(code -> authorities.add(new SimpleGrantedAuthority(code)));
        permissions.roles().forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
        return authorities;
    }
}
