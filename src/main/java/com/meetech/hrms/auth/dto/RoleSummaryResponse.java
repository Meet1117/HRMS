package com.meetech.hrms.auth.dto;

/** @param allPermissions true for Super Admin (has everything, not editable) */
public record RoleSummaryResponse(
        Long id, String code, String name, String description, boolean allPermissions, long permissionCount,
        Long version) {
}
