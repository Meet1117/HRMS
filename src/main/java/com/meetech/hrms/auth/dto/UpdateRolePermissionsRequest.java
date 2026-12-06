package com.meetech.hrms.auth.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.common.security.DataScope;

/**
 * The complete new permission list of a role (replaces the old one).
 *
 * @param version the role version you loaded – a newer one means someone else changed it (409)
 */
public record UpdateRolePermissionsRequest(
        @NotNull Long version,
        @NotNull @Size(max = 200) List<@Valid @NotNull Entry> permissions) {

    /** @param scope required for scoped permissions, must be null for the others */
    public record Entry(@NotBlank @Size(max = 60) String code, DataScope scope) {
    }
}
