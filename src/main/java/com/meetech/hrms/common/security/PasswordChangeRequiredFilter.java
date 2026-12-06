package com.meetech.hrms.common.security;

import java.io.IOException;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.util.AppConstants;
import com.meetech.hrms.common.web.PageRequests;
import com.meetech.hrms.common.web.PageRoutes;

import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * While a user must change their password (first login, or after an admin reset), every API call
 * except the few needed to change it is refused with 403 {@code PASSWORD_CHANGE_REQUIRED}
 * ({@code api.js} reacts by opening the change-password page), and opening any other page
 * redirects to the change-password page (and back afterwards).
 *
 * <p>Not a {@code @Component}: it is added to the security filter chain only (see SecurityConfig).
 */
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    private static final String API_PREFIX = AppConstants.API_BASE_PATH + "/";
    /** Changing the password, plus the public auth endpoints (signing in again must always work). */
    private static final Set<String> ALLOWED = Set.of(
            AppConstants.API_BASE_PATH + "/auth/me",
            AppConstants.API_BASE_PATH + "/auth/change-password",
            AppConstants.API_BASE_PATH + "/auth/logout",
            AppConstants.API_BASE_PATH + "/auth/login",
            AppConstants.API_BASE_PATH + "/auth/forgot-password",
            AppConstants.API_BASE_PATH + "/auth/reset-password");
    /** Pages that stay reachable: the change-password page itself and the sign-in pages. */
    private static final Set<String> ALLOWED_PAGES = Set.of(
            PageRoutes.CHANGE_PASSWORD, PageRoutes.LOGIN, PageRoutes.FORGOT_PASSWORD, PageRoutes.RESET_PASSWORD,
            "/error");

    private final SecurityErrorWriter securityErrorWriter;

    public PasswordChangeRequiredFilter(SecurityErrorWriter securityErrorWriter) {
        this.securityErrorWriter = securityErrorWriter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean mustChangePassword = SecurityUtils.currentUser().map(CurrentUser::mustChangePassword).orElse(false);
        if (mustChangePassword) {
            String path = PageRequests.path(request);
            if (path.startsWith(API_PREFIX) && !ALLOWED.contains(path)) {
                securityErrorWriter.write(response, HttpStatus.FORBIDDEN, ErrorCode.PASSWORD_CHANGE_REQUIRED);
                return;
            }
            if (PageRequests.isPageRequest(request) && !ALLOWED_PAGES.contains(path)) {
                response.sendRedirect(PageRequests.withRedirectBack(request, PageRoutes.CHANGE_PASSWORD));
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
