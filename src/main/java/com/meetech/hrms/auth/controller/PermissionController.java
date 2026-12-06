package com.meetech.hrms.auth.controller;

import java.util.List;

import com.meetech.hrms.auth.dto.PermissionResponse;
import com.meetech.hrms.auth.service.RoleService;
import com.meetech.hrms.common.web.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Roles & permissions")
@RestController
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final RoleService roleService;

    @Operation(summary = "The permission catalogue, in display order")
    @GetMapping
    @PreAuthorize("hasAuthority('role.view')")
    public ResponseEntity<ApiResponse<List<PermissionResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(roleService.listPermissions()));
    }
}
