package com.meetech.hrms.organization.controller;

import java.util.List;

import jakarta.validation.Valid;

import com.meetech.hrms.common.web.ApiResponse;
import com.meetech.hrms.organization.dto.WeeklyOffRuleRequest;
import com.meetech.hrms.organization.dto.WeeklyOffRuleResponse;
import com.meetech.hrms.organization.service.WeeklyOffRuleService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Config – Weekly offs")
@RestController
@RequestMapping("/api/v1/weekly-off-rules")
@RequiredArgsConstructor
public class WeeklyOffRuleController {

    private final WeeklyOffRuleService service;

    @Operation(summary = "List rules (paged), optionally for one branch")
    @GetMapping
    @PreAuthorize("hasAuthority('weekly_off.view')")
    public ResponseEntity<ApiResponse<List<WeeklyOffRuleResponse>>> list(
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "dayOfWeek", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.page(service.list(branchId, active, pageable)));
    }

    @Operation(summary = "Get one rule")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('weekly_off.view')")
    public ResponseEntity<ApiResponse<WeeklyOffRuleResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service.get(id)));
    }

    @Operation(summary = "Create a rule")
    @PostMapping
    @PreAuthorize("hasAuthority('weekly_off.manage')")
    public ResponseEntity<ApiResponse<WeeklyOffRuleResponse>> create(@Valid @RequestBody WeeklyOffRuleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(service.create(request), "Created"));
    }

    @Operation(summary = "Update a rule (send the version you loaded)")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('weekly_off.manage')")
    public ResponseEntity<ApiResponse<WeeklyOffRuleResponse>> update(
            @PathVariable Long id, @Valid @RequestBody WeeklyOffRuleRequest request) {
        return ResponseEntity.ok(ApiResponse.success(service.update(id, request), "Saved"));
    }

    @Operation(summary = "Deactivate a rule")
    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('weekly_off.manage')")
    public ResponseEntity<ApiResponse<WeeklyOffRuleResponse>> deactivate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service.setActive(id, false), "Deactivated"));
    }

    @Operation(summary = "Activate a rule again")
    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('weekly_off.manage')")
    public ResponseEntity<ApiResponse<WeeklyOffRuleResponse>> activate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service.setActive(id, true), "Activated"));
    }
}
