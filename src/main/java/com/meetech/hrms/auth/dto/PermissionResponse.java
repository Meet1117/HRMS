package com.meetech.hrms.auth.dto;

/** @param hasScope true if this permission is granted with a data scope (SELF … ALL) */
public record PermissionResponse(String code, String module, String description, boolean hasScope) {
}
