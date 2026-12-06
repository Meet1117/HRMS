package com.meetech.hrms.auth.dto;

import com.meetech.hrms.common.security.DataScope;

/** @param scope null for permissions without a data scope */
public record RolePermissionResponse(String code, DataScope scope) {
}
