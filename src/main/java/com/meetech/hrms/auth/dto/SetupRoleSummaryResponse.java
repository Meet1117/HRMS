package com.meetech.hrms.auth.dto;

/**
 * A Setup role in the Setup → Roles list.
 *
 * @param system   built-in (Administrator, Standard User) – cannot be deleted
 * @param allPages Administrator – every page and Setup, cannot be edited
 */
public record SetupRoleSummaryResponse(
        Long id, String code, String name, String description, boolean setupAccess, boolean system,
        boolean allPages, long pageCount, long userCount) {
}
