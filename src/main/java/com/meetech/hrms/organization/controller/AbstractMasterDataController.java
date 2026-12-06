package com.meetech.hrms.organization.controller;

import java.util.Arrays;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.common.web.ApiResponse;
import com.meetech.hrms.organization.dto.MasterDataRequest;
import com.meetech.hrms.organization.dto.MasterOptionResponse;
import com.meetech.hrms.organization.service.AbstractMasterDataService;

import io.swagger.v3.oas.annotations.Operation;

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
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The same endpoints for every code + name master (one Config page each). Each master has its own
 * permission pair, named by {@link #permissionModule()}: reading needs {@code <module>.view},
 * changing needs {@code <module>.manage}. Masters are deactivated, never deleted.
 *
 * <p>The {@code @PreAuthorize} expressions read the pair from the concrete controller
 * ({@code #root.this}), so every subclass is protected without repeating the endpoints.
 */
public abstract class AbstractMasterDataController<Q extends MasterDataRequest, R> {

    protected abstract AbstractMasterDataService<?, Q, R> service();

    /** Permission module of this master, e.g. {@code "department"} → department.view / department.manage. */
    public abstract String permissionModule();

    public final String viewPermission() {
        return permissionModule() + ".view";
    }

    public final String managePermission() {
        return permissionModule() + ".manage";
    }

    /** Employee pages pick masters too (forms and list filters). */
    protected static final String[] EMPLOYEE_PERMISSIONS = {"employee.view", "employee.create", "employee.edit"};

    /**
     * Who may load the drop-down options: viewers of this master, the employee pages, plus viewers of
     * pages whose forms pick from it (e.g. the Shifts form picks a branch). Override to add those.
     */
    public String[] optionPermissions() {
        return withEmployeePages(viewPermission());
    }

    protected static String[] withEmployeePages(String... permissions) {
        String[] all = Arrays.copyOf(permissions, permissions.length + EMPLOYEE_PERMISSIONS.length);
        System.arraycopy(EMPLOYEE_PERMISSIONS, 0, all, permissions.length, EMPLOYEE_PERMISSIONS.length);
        return all;
    }

    @Operation(summary = "Active entries (id, code, name) for drop-downs on other pages")
    @GetMapping("/options")
    @PreAuthorize("hasAnyAuthority(#root.this.optionPermissions())")
    public ResponseEntity<ApiResponse<List<MasterOptionResponse>>> options() {
        return ResponseEntity.ok(ApiResponse.success(service().options()));
    }

    @Operation(summary = "List (paged). search = code or name contains; active = true/false/omit")
    @GetMapping
    @PreAuthorize("hasAuthority(#root.this.viewPermission())")
    public ResponseEntity<ApiResponse<List<R>>> list(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.page(service().list(search, active, pageable)));
    }

    @Operation(summary = "Get one")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority(#root.this.viewPermission())")
    public ResponseEntity<ApiResponse<R>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service().get(id)));
    }

    @Operation(summary = "Create")
    @PostMapping
    @PreAuthorize("hasAuthority(#root.this.managePermission())")
    public ResponseEntity<ApiResponse<R>> create(@Valid @RequestBody Q request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(service().create(request), "Created"));
    }

    @Operation(summary = "Update (send the version you loaded)")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority(#root.this.managePermission())")
    public ResponseEntity<ApiResponse<R>> update(@PathVariable Long id, @Valid @RequestBody Q request) {
        return ResponseEntity.ok(ApiResponse.success(service().update(id, request), "Saved"));
    }

    @Operation(summary = "Deactivate (hidden from new selections, kept for history)")
    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority(#root.this.managePermission())")
    public ResponseEntity<ApiResponse<R>> deactivate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service().setActive(id, false), "Deactivated"));
    }

    @Operation(summary = "Activate again")
    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority(#root.this.managePermission())")
    public ResponseEntity<ApiResponse<R>> activate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service().setActive(id, true), "Activated"));
    }
}
