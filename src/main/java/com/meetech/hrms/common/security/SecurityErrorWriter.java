package com.meetech.hrms.common.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.exception.ErrorResponse;
import com.meetech.hrms.common.web.PageRequests;
import com.meetech.hrms.common.web.PageRoutes;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.session.SessionInformationExpiredEvent;
import org.springframework.security.web.session.SessionInformationExpiredStrategy;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

/**
 * Answers 401/403 errors raised inside the security filter chain (before any controller runs).
 * API calls get the same JSON format as {@code GlobalExceptionHandler}; a browser opening a page
 * without a session is redirected to the login page instead (and comes back after signing in).
 */
@Component
@RequiredArgsConstructor
public class SecurityErrorWriter
        implements AuthenticationEntryPoint, AccessDeniedHandler, SessionInformationExpiredStrategy {

    private final JsonMapper jsonMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        if (PageRequests.isPageRequest(request)) {
            response.sendRedirect(PageRequests.withRedirectBack(request, PageRoutes.LOGIN));
            return;
        }
        write(response, HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHENTICATED);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        ErrorCode code = ex instanceof CsrfException ? ErrorCode.CSRF_TOKEN_INVALID : ErrorCode.ACCESS_DENIED;
        write(response, HttpStatus.FORBIDDEN, code);
    }

    /** A session that was expired on purpose (password changed/reset elsewhere). */
    @Override
    public void onExpiredSessionDetected(SessionInformationExpiredEvent event) throws IOException {
        HttpServletRequest request = event.getRequest();
        if (PageRequests.isPageRequest(request)) {
            event.getResponse().sendRedirect(
                    PageRequests.withRedirectBack(request, PageRoutes.LOGIN) + "&reason=expired");
            return;
        }
        write(event.getResponse(), HttpStatus.UNAUTHORIZED, ErrorCode.SESSION_EXPIRED);
    }

    public void write(HttpServletResponse response, HttpStatus status, ErrorCode code) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        jsonMapper.writeValue(response.getOutputStream(), ErrorResponse.of(code, code.defaultMessage()));
    }
}
