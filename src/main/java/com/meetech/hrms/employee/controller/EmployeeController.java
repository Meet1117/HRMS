package com.meetech.hrms.employee.controller;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.common.web.ApiResponse;
import com.meetech.hrms.employee.dto.BankDetailsRequest;
import com.meetech.hrms.employee.dto.BankDetailsResponse;
import com.meetech.hrms.employee.dto.EmployeeCreateRequest;
import com.meetech.hrms.employee.dto.EmployeeFilter;
import com.meetech.hrms.employee.dto.EmployeeListItem;
import com.meetech.hrms.employee.dto.EmployeeOption;
import com.meetech.hrms.employee.dto.EmployeeResponse;
import com.meetech.hrms.employee.dto.EmployeeUpdateRequest;
import com.meetech.hrms.employee.dto.ExitRequest;
import com.meetech.hrms.employee.dto.JobChangeRequest;
import com.meetech.hrms.employee.dto.JobHistoryResponse;
import com.meetech.hrms.employee.dto.RejoinRequest;
import com.meetech.hrms.employee.dto.RevealResponse;
import com.meetech.hrms.employee.dto.StatutoryIdsRequest;
import com.meetech.hrms.employee.dto.StatutoryIdsResponse;
import com.meetech.hrms.employee.service.EmployeeSensitiveDataService;
import com.meetech.hrms.employee.service.EmployeeSensitiveDataService.StatutoryField;
import com.meetech.hrms.employee.service.EmployeeService;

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

/**
 * Employee master. Every read is limited to the caller's data scope (out of scope = 404).
 * Job fields change only through POST /{id}/job-changes.
 */
@Tag(name = "Employees")
@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;
    private final EmployeeSensitiveDataService sensitiveDataService;

    @Operation(summary = "Employees in your data scope (paged). search = name, code, email or mobile; "
            + "status = CURRENT (not exited) or a status")
    @GetMapping
    @PreAuthorize("hasAuthority('employee.view')")
    public ResponseEntity<ApiResponse<List<EmployeeListItem>>> list(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) @Pattern(regexp = EmployeeFilter.STATUS_PATTERN) String status,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) Long employmentTypeId,
            @PageableDefault(size = 20, sort = "firstName", direction = Sort.Direction.ASC) Pageable pageable) {
        EmployeeFilter filter = new EmployeeFilter(search, status, branchId, departmentId, designationId, employmentTypeId);
        return ResponseEntity.ok(ApiResponse.page(employeeService.list(filter, pageable)));
    }

    @Operation(summary = "Current employees (id, code, name, designation) for the manager / HR-manager pickers")
    @GetMapping("/options")
    @PreAuthorize("hasAnyAuthority('employee.create', 'employee.edit')")
    public ResponseEntity<ApiResponse<List<EmployeeOption>>> options() {
        return ResponseEntity.ok(ApiResponse.success(employeeService.options()));
    }

    @Operation(summary = "One employee")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('employee.view')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.get(id)));
    }

    @Operation(summary = "Add an employee (optionally assigning an existing user account by username)")
    @PostMapping
    @PreAuthorize("hasAuthority('employee.create')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> create(@Valid @RequestBody EmployeeCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(employeeService.create(request), "Employee added"));
    }

    @Operation(summary = "Edit everything but the job (sections sent as null stay as they are)")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('employee.edit')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> update(@PathVariable Long id,
                                                                @Valid @RequestBody EmployeeUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.update(id, request), "Saved"));
    }

    @Operation(summary = "Record a job change (promotion, transfer, manager change…) effective today or earlier")
    @PostMapping("/{id}/job-changes")
    @PreAuthorize("hasAuthority('employee.edit')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> changeJob(@PathVariable Long id,
                                                                   @Valid @RequestBody JobChangeRequest request) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.changeJob(id, request), "Job change recorded"));
    }

    @Operation(summary = "The employee leaves: status Exited, account deactivated and signed out")
    @PostMapping("/{id}/exit")
    @PreAuthorize("hasAuthority('employee.edit')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> exit(@PathVariable Long id,
                                                              @Valid @RequestBody ExitRequest request) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.exit(id, request), "Exit recorded"));
    }

    @Operation(summary = "An exited employee re-joins: status Active/Probation, account activated again")
    @PostMapping("/{id}/rejoin")
    @PreAuthorize("hasAuthority('employee.edit')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> rejoin(@PathVariable Long id,
                                                                @Valid @RequestBody RejoinRequest request) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.rejoin(id, request), "Re-join recorded"));
    }

    @Operation(summary = "Job history, newest first")
    @GetMapping("/{id}/job-history")
    @PreAuthorize("hasAuthority('employee.view')")
    public ResponseEntity<ApiResponse<List<JobHistoryResponse>>> jobHistory(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.jobHistory(id)));
    }

    // ------------------------------------------------------------------ bank details

    @Operation(summary = "Bank details (account number masked)")
    @GetMapping("/{id}/bank")
    @PreAuthorize("hasAuthority('employee.view')")
    public ResponseEntity<ApiResponse<BankDetailsResponse>> bank(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(sensitiveDataService.getBank(id)));
    }

    @Operation(summary = "Save bank details")
    @PutMapping("/{id}/bank")
    @PreAuthorize("hasAuthority('employee.edit')")
    public ResponseEntity<ApiResponse<BankDetailsResponse>> saveBank(@PathVariable Long id,
                                                                     @Valid @RequestBody BankDetailsRequest request) {
        return ResponseEntity.ok(ApiResponse.success(sensitiveDataService.saveBank(id, request), "Bank details saved"));
    }

    @Operation(summary = "Show the full account number (logged)")
    @GetMapping("/{id}/bank/reveal")
    @PreAuthorize("hasAuthority('employee.bank.view')")
    public ResponseEntity<ApiResponse<RevealResponse>> revealBank(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(sensitiveDataService.revealBankAccount(id)));
    }

    // ------------------------------------------------------------------ statutory IDs

    @Operation(summary = "Statutory IDs (PAN, Aadhaar, passport masked)")
    @GetMapping("/{id}/statutory")
    @PreAuthorize("hasAuthority('employee.view')")
    public ResponseEntity<ApiResponse<StatutoryIdsResponse>> statutory(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(sensitiveDataService.getStatutory(id)));
    }

    @Operation(summary = "Save statutory IDs (null = keep, empty = remove)")
    @PutMapping("/{id}/statutory")
    @PreAuthorize("hasAuthority('employee.edit')")
    public ResponseEntity<ApiResponse<StatutoryIdsResponse>> saveStatutory(
            @PathVariable Long id, @Valid @RequestBody StatutoryIdsRequest request) {
        return ResponseEntity.ok(ApiResponse.success(sensitiveDataService.saveStatutory(id, request), "Statutory IDs saved"));
    }

    @Operation(summary = "Show one full statutory ID (logged)")
    @GetMapping("/{id}/statutory/reveal")
    @PreAuthorize("hasAuthority('employee.statutory.view')")
    public ResponseEntity<ApiResponse<RevealResponse>> revealStatutory(@PathVariable Long id,
                                                                       @RequestParam StatutoryField field) {
        return ResponseEntity.ok(ApiResponse.success(sensitiveDataService.revealStatutory(id, field)));
    }
}
