package com.meetech.hrms.common.web;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import com.meetech.hrms.common.util.AppConstants;

import org.springframework.http.HttpMethod;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;

/**
 * Tells a browser opening a page apart from an API call, so security errors can be answered
 * with a redirect (pages) or the standard JSON error (API).
 * A page request is a GET outside {@code /api/} whose Accept header explicitly asks for HTML,
 * which is what browsers send when navigating. {@code api.js} sends {@code Accept: application/json}.
 */
public final class PageRequests {

    private static final String API_PREFIX = AppConstants.API_BASE_PATH + "/";

    private PageRequests() {
    }

    public static boolean isPageRequest(HttpServletRequest request) {
        if (!HttpMethod.GET.matches(request.getMethod()) || path(request).startsWith(API_PREFIX)) {
            return false;
        }
        String accept = request.getHeader("Accept");
        if (accept == null) {
            return false;
        }
        try {
            List<MediaType> types = MediaType.parseMediaTypes(accept);
            return types.stream().anyMatch(type -> !type.isWildcardType() && type.includes(MediaType.TEXT_HTML));
        } catch (InvalidMediaTypeException ex) {
            return false;
        }
    }

    /** Request path without the context path, e.g. {@code /settings/roles}. */
    public static String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    /**
     * URL of {@code page} with {@code ?redirect=} pointing back at the current request
     * (path + query), so the user returns here afterwards.
     */
    public static String withRedirectBack(HttpServletRequest request, String page) {
        String current = path(request) + (request.getQueryString() == null ? "" : "?" + request.getQueryString());
        return request.getContextPath() + page + "?redirect=" + URLEncoder.encode(current, StandardCharsets.UTF_8);
    }
}
