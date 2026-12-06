package com.meetech.hrms.auth.controller;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.auth.dto.AccountOptionResponse;
import com.meetech.hrms.auth.service.UserAccountService;
import com.meetech.hrms.common.web.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The "User account" search on the employee form: accounts (made in Setup → Users) that no other
 * employee has yet. For people who add or edit employees – they don't need Setup access for this.
 */
@Tag(name = "Employees – account search")
@Validated
@RestController
@RequestMapping("/api/v1/users/assignable")
@RequiredArgsConstructor
public class AssignableAccountController {

    private final UserAccountService userAccountService;

    @Operation(summary = "Accounts without an employee whose username, name or email contains q (3+ characters), "
            + "best matches first. employeeId: also offer that employee's own account.")
    @GetMapping
    @PreAuthorize("hasAnyAuthority('employee.create', 'employee.edit')")
    public ResponseEntity<ApiResponse<List<AccountOptionResponse>>> search(
            @RequestParam @NotBlank @Size(min = UserAccountService.SEARCH_MIN_LENGTH, max = 100) String q,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(defaultValue = "10") @Min(1) @Max(UserAccountService.SEARCH_MAX_RESULTS) int limit) {
        return ResponseEntity.ok(ApiResponse.success(userAccountService.searchAssignable(q, employeeId, limit)));
    }
}
