package com.meetech.hrms.auth.controller;

import java.util.List;

import jakarta.validation.constraints.Size;

import com.meetech.hrms.auth.dto.SignInLogResponse;
import com.meetech.hrms.auth.entity.SignInOutcome;
import com.meetech.hrms.auth.service.SignInLogService;
import com.meetech.hrms.common.web.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Setup → User Logs: every sign-in attempt. Needs {@code setup.access}. */
@Tag(name = "Setup – User logs")
@Validated
@RestController
@RequestMapping("/api/v1/sign-in-logs")
@RequiredArgsConstructor
public class SignInLogController {

    private final SignInLogService signInLogService;

    @Operation(summary = "Sign-in attempts, newest first (paged). search = username or name")
    @GetMapping
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<List<SignInLogResponse>>> list(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) SignInOutcome outcome,
            @RequestParam(required = false) Long userId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.page(signInLogService.list(search, outcome, userId, pageable)));
    }
}
