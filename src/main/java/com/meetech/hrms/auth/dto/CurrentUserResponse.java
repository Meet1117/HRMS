package com.meetech.hrms.auth.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * The logged-in user as the frontend sees it. Never contains the password hash or lock details.
 *
 * @param roles       role codes, e.g. ["EMPLOYEE", "MANAGER"]
 * @param permissions granted permission code → data scope (null for permissions without scope);
 *                    the frontend uses it only to show/hide UI – the backend checks every call
 */
public record CurrentUserResponse(
        Long id,
        String username,
        String email,
        String displayName,
        boolean mustChangePassword,
        Instant lastLoginAt,
        List<String> roles,
        Map<String, String> permissions) {
}
