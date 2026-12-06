package com.meetech.hrms.auth.dto;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Create or edit a Setup role (Setup → Roles).
 *
 * @param setupAccess whether accounts with this role may open Setup
 * @param pages       codes of the pages the role allows (the complete list – replaces the old one)
 * @param version     required when editing: the version you loaded
 */
public record SetupRoleRequest(
        @NotBlank(message = "Enter a name.") @Size(max = 100) String name,
        @Size(max = 255) String description,
        @NotNull(message = "Choose whether the role can open Setup.") Boolean setupAccess,
        @NotNull @Size(max = 100) Set<@NotBlank @Size(max = 40) String> pages,
        Long version) {
}
