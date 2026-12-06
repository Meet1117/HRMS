package com.meetech.hrms.auth.dto;

import java.util.List;

/**
 * One Setup role with the pages it allows.
 *
 * @param pages   codes of the allowed pages (every page for Administrator)
 * @param version send back in the update request (optimistic locking)
 */
public record SetupRoleDetailResponse(
        Long id, String code, String name, String description, boolean setupAccess, boolean system,
        boolean allPages, List<String> pages, long userCount, Long version) {
}
