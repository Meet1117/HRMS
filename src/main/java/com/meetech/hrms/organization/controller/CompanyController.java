package com.meetech.hrms.organization.controller;

import java.util.Arrays;
import java.util.List;

import jakarta.validation.Valid;

import com.meetech.hrms.common.web.ApiResponse;
import com.meetech.hrms.organization.dto.CompanyRequest;
import com.meetech.hrms.organization.dto.CompanyResponse;
import com.meetech.hrms.organization.dto.OptionResponse;
import com.meetech.hrms.organization.entity.IndianState;
import com.meetech.hrms.organization.service.CompanyService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Setup – Company")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;

    @Operation(summary = "The company profile (data is null until it is saved the first time)")
    @GetMapping("/company")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<CompanyResponse>> get() {
        return ResponseEntity.ok(ApiResponse.success(companyService.get().orElse(null)));
    }

    @Operation(summary = "Create or update the company profile")
    @PutMapping("/company")
    @PreAuthorize("hasAuthority('setup.access')")
    public ResponseEntity<ApiResponse<CompanyResponse>> save(@Valid @RequestBody CompanyRequest request) {
        return ResponseEntity.ok(ApiResponse.success(companyService.save(request), "Company details saved"));
    }

    @Operation(summary = "States and union territories of India, for drop-downs")
    @GetMapping("/reference/indian-states")
    @PreAuthorize("hasAnyAuthority('setup.access', 'branch.view', 'employee.view', 'employee.create', 'employee.edit')")
    public ResponseEntity<ApiResponse<List<OptionResponse>>> indianStates() {
        return ResponseEntity.ok(ApiResponse.success(Arrays.stream(IndianState.values())
                .map(state -> new OptionResponse(state.name(), state.label()))
                .toList()));
    }
}
