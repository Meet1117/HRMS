package com.meetech.hrms.auth.dto;

/** A Setup role for drop-downs (Setup → Users form and filter). */
public record SetupRoleOptionResponse(Long id, String code, String name, boolean setupAccess) {
}
