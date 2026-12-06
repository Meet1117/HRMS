package com.meetech.hrms.support;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import jakarta.servlet.http.Cookie;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Sends a CSRF token the way api.js does: the same value in the {@code XSRF-TOKEN} cookie and the
 * {@code X-XSRF-TOKEN} header (double-submit). Spring's {@code csrf()} helper uses a different
 * header name, so it doesn't match our cookie-based setup.
 */
public final class Xsrf {

    private Xsrf() {
    }

    public static RequestPostProcessor xsrf() {
        return request -> {
            String token = UUID.randomUUID().toString();
            List<Cookie> cookies = new ArrayList<>();
            if (request.getCookies() != null) {
                Arrays.stream(request.getCookies())
                        .filter(cookie -> !"XSRF-TOKEN".equals(cookie.getName()))
                        .forEach(cookies::add);
            }
            cookies.add(new Cookie("XSRF-TOKEN", token));
            request.setCookies(cookies.toArray(Cookie[]::new));
            request.addHeader("X-XSRF-TOKEN", token);
            return request;
        };
    }
}
