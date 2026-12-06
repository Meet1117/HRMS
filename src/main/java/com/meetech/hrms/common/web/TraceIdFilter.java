package com.meetech.hrms.common.web;

import java.io.IOException;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.meetech.hrms.common.util.AppConstants;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives every request a short trace id. It is put in the logging MDC (so every log line has it),
 * returned in the {@code X-Trace-Id} header and included in error responses, so a user can quote
 * it and we can find the matching logs.
 *
 * <p>Runs before Spring Security so security errors (401/403) carry the trace id too.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    private static final int TRACE_ID_LENGTH = 16;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String traceId = newTraceId();
        MDC.put(AppConstants.TRACE_ID_MDC_KEY, traceId);
        response.setHeader(AppConstants.TRACE_ID_HEADER, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(AppConstants.TRACE_ID_MDC_KEY);
        }
    }

    /** Returns the current request's trace id, or a fresh one if called outside a request. */
    public static String currentTraceId() {
        String traceId = MDC.get(AppConstants.TRACE_ID_MDC_KEY);
        return traceId != null ? traceId : newTraceId();
    }

    private static String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, TRACE_ID_LENGTH);
    }
}
