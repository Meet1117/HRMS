package com.meetech.hrms.auth.controller;

import java.util.List;

import jakarta.validation.Valid;

import com.meetech.hrms.auth.dto.AppPageResponse;
import com.meetech.hrms.auth.dto.SetupRoleDetailResponse;
import com.meetech.hrms.auth.dto.SetupRoleOptionResponse;
import com.meetech.hrms.auth.dto.SetupRoleRequest;
import com.meetech.hrms.auth.dto.SetupRoleSummaryResponse;
import com.meetech.hrms.auth.service.SetupRoleService;
import com.meetech.hrms.common.security.CurrentUser;
import com.meetech.hrms.common.web.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Setup → Roles: Setup roles (page ceiling + Setup access). Needs {@code setup.access}. */
@Tag(name = "Setup – Roles")
@RestController
@RequestMapping("/api/v1/setup-roles")
@RequiredArgsConstructor
public class SetupRoleController {

    private final SetupRoleService setupRoleService;

    @Operation(summary = "Every Setup role with its page and user counts")
    @GetMapping
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<List<SetupRoleSummaryResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(setupRoleService.list()));
    }

    @Operation(summary = "Every Setup role (id, name, Setup access) for drop-downs")
    @GetMapping("/options")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<List<SetupRoleOptionResponse>>> options() {
        return ResponseEntity.ok(ApiResponse.success(setupRoleService.options()));
    }

    @Operation(summary = "The pages a Setup role can allow, in sidebar order")
    @GetMapping("/pages")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<List<AppPageResponse>>> pages() {
        return ResponseEntity.ok(ApiResponse.success(setupRoleService.pages()));
    }

    @Operation(summary = "One Setup role with the pages it allows")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<SetupRoleDetailResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(setupRoleService.get(id)));
    }

    @Operation(summary = "Create a Setup role")
    @PostMapping
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<SetupRoleDetailResponse>> create(
            @Valid @RequestBody SetupRoleRequest request, @AuthenticationPrincipal CurrentUser actor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                setupRoleService.create(request, actor.id()), "Role created"));
    }

    @Operation(summary = "Edit name, Setup access and pages (not Administrator; send the version you loaded)")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<SetupRoleDetailResponse>> update(
            @PathVariable Long id, @Valid @RequestBody SetupRoleRequest request,
            @AuthenticationPrincipal CurrentUser actor) {
        return ResponseEntity.ok(ApiResponse.success(setupRoleService.update(id, request, actor.id()), "Role saved"));
    }

    @Operation(summary = "Delete a custom role that no account holds")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id, @AuthenticationPrincipal CurrentUser actor) {
        setupRoleService.delete(id, actor.id());
        return ResponseEntity.ok(ApiResponse.success(null, "Role deleted"));
    }
}
