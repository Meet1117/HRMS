package com.meetech.hrms.auth.controller;

import java.util.List;

import jakarta.validation.Valid;

import com.meetech.hrms.auth.dto.RoleDetailResponse;
import com.meetech.hrms.auth.dto.RoleOptionResponse;
import com.meetech.hrms.auth.dto.RoleSummaryResponse;
import com.meetech.hrms.auth.dto.UpdateRolePermissionsRequest;
import com.meetech.hrms.auth.service.RoleService;
import com.meetech.hrms.common.security.CurrentUser;
import com.meetech.hrms.common.web.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Roles & permissions")
@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @Operation(summary = "All roles with their permission counts")
    @GetMapping
    @PreAuthorize("hasAuthority('role.view')")
    public ResponseEntity<ApiResponse<List<RoleSummaryResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(roleService.listRoles()));
    }

    @Operation(summary = "Software roles (code, name) for the Setup → Users form")
    @GetMapping("/options")
    @PreAuthorize("hasAnyAuthority('role.view', 'setup.access')")
    public ResponseEntity<ApiResponse<List<RoleOptionResponse>>> options() {
        return ResponseEntity.ok(ApiResponse.success(roleService.listRoleOptions()));
    }

    @Operation(summary = "One role with the permissions (and scopes) it grants")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('role.view')")
    public ResponseEntity<ApiResponse<RoleDetailResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(roleService.getRole(id)));
    }

    @Operation(summary = "Replace a role's permissions (not allowed for Super Admin)")
    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasAuthority('role.manage')")
    public ResponseEntity<ApiResponse<RoleDetailResponse>> updatePermissions(
            @PathVariable Long id, @Valid @RequestBody UpdateRolePermissionsRequest request,
            @AuthenticationPrincipal CurrentUser user) {
        return ResponseEntity.ok(ApiResponse.success(
                roleService.updatePermissions(id, request, user.id()), "Permissions saved"));
    }
}
