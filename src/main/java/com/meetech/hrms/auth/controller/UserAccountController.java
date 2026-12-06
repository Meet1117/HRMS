package com.meetech.hrms.auth.controller;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.auth.dto.PasswordEmailResponse;
import com.meetech.hrms.auth.dto.UserAccountRequest;
import com.meetech.hrms.auth.dto.UserAccountResponse;
import com.meetech.hrms.auth.dto.UserAccountStatus;
import com.meetech.hrms.auth.service.SetupUserService;
import com.meetech.hrms.common.security.CurrentUser;
import com.meetech.hrms.common.web.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Setup → Users: user accounts with their Setup role and software roles. Needs {@code setup.access}. */
@Tag(name = "Setup – Users")
@Validated
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserAccountController {

    private final SetupUserService setupUserService;

    @Operation(summary = "Accounts (paged). search = name, username or email; status / setupRoleId filter")
    @GetMapping
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<List<UserAccountResponse>>> list(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) UserAccountStatus status,
            @RequestParam(required = false) Long setupRoleId,
            @PageableDefault(size = 20, sort = "displayName", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.page(setupUserService.list(search, status, setupRoleId, pageable)));
    }

    @Operation(summary = "One account")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<UserAccountResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(setupUserService.get(id)));
    }

    @Operation(summary = "Create an account and email the set-password link")
    @PostMapping
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<UserAccountResponse>> create(
            @Valid @RequestBody UserAccountRequest request, @AuthenticationPrincipal CurrentUser actor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                setupUserService.create(request, actor.id()), "User created – invitation sent"));
    }

    @Operation(summary = "Edit details, Setup role and software roles (send the version you loaded)")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<UserAccountResponse>> update(
            @PathVariable Long id, @Valid @RequestBody UserAccountRequest request,
            @AuthenticationPrincipal CurrentUser actor) {
        return ResponseEntity.ok(ApiResponse.success(setupUserService.update(id, request, actor.id()), "User saved"));
    }

    @Operation(summary = "Deactivate: can't sign in, signed out everywhere")
    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<UserAccountResponse>> deactivate(
            @PathVariable Long id, @AuthenticationPrincipal CurrentUser actor) {
        return ResponseEntity.ok(ApiResponse.success(setupUserService.setActive(id, false, actor.id()), "Deactivated"));
    }

    @Operation(summary = "Activate again")
    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<UserAccountResponse>> activate(
            @PathVariable Long id, @AuthenticationPrincipal CurrentUser actor) {
        return ResponseEntity.ok(ApiResponse.success(setupUserService.setActive(id, true, actor.id()), "Activated"));
    }

    @Operation(summary = "Unlock after too many wrong passwords")
    @PostMapping("/{id}/unlock")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<UserAccountResponse>> unlock(
            @PathVariable Long id, @AuthenticationPrincipal CurrentUser actor) {
        return ResponseEntity.ok(ApiResponse.success(setupUserService.unlock(id, actor.id()), "Unlocked"));
    }

    @Operation(summary = "Email a password link: the invitation if no password was chosen yet, else a reset link")
    @PostMapping("/{id}/password-email")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<PasswordEmailResponse>> sendPasswordEmail(
            @PathVariable Long id, @AuthenticationPrincipal CurrentUser actor) {
        PasswordEmailResponse sent = setupUserService.sendPasswordEmail(id, actor.id());
        return ResponseEntity.ok(ApiResponse.success(sent,
                PasswordEmailResponse.INVITATION.equals(sent.kind()) ? "Invitation sent" : "Password reset link sent"));
    }

    @Operation(summary = "Delete the account for good (hard delete; its sign-in logs are kept)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id, @AuthenticationPrincipal CurrentUser actor) {
        setupUserService.delete(id, actor.id());
        return ResponseEntity.ok(ApiResponse.success(null, "User deleted"));
    }
}
