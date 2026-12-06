package com.meetech.hrms.auth.dto;

import java.util.List;

/** @param version send back in the update request (optimistic locking) */
public record RoleDetailResponse(
        Long id, String code, String name, String description, boolean allPermissions, Long version,
        List<RolePermissionResponse> permissions) {
}
