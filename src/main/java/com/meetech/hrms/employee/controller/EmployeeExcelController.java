package com.meetech.hrms.employee.controller;

import java.time.Clock;
import java.time.LocalDate;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.common.util.AppConstants;
import com.meetech.hrms.common.web.ApiResponse;
import com.meetech.hrms.employee.dto.EmployeeFilter;
import com.meetech.hrms.employee.dto.ImportReport;
import com.meetech.hrms.employee.service.EmployeeExcelService;
import com.meetech.hrms.employee.service.EmployeeImportService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Excel files of the employee master: export of the list, the import template, and the import. */
@Tag(name = "Employees – Excel")
@Validated
@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
public class EmployeeExcelController {

    static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final EmployeeExcelService excelService;
    private final EmployeeImportService importService;
    private final Clock clock;

    @Operation(summary = "The list (same filters as GET /employees, your data scope) as an Excel file. "
            + "Bank account, PAN and Aadhaar are never included.")
    @GetMapping("/export")
    @PreAuthorize("hasAuthority('employee.view')")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) @Pattern(regexp = EmployeeFilter.STATUS_PATTERN) String status,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) Long employmentTypeId) {
        EmployeeFilter filter =
                new EmployeeFilter(search, status, branchId, departmentId, designationId, employmentTypeId);
        LocalDate today = LocalDate.now(clock.withZone(AppConstants.IST));
        return file(excelService.export(filter), "employees-" + today + ".xlsx");
    }

    @Operation(summary = "The import template: headings, drop-down lists and instructions")
    @GetMapping("/import/template")
    @PreAuthorize("hasAuthority('employee.import')")
    public ResponseEntity<byte[]> template() {
        return file(excelService.template(), "employee-import-template.xlsx");
    }

    @Operation(summary = "Check an import file: every problem by row and column. Saves nothing.")
    @PostMapping(value = "/import/check", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('employee.import')")
    public ResponseEntity<ApiResponse<ImportReport>> check(@RequestPart("file") MultipartFile file) {
        ImportReport report = importService.check(file);
        return ResponseEntity.ok(ApiResponse.success(report, report.errors().isEmpty()
                ? "All " + report.totalRows() + " rows are correct" : report.errors().size() + " problems found"));
    }

    @Operation(summary = "Import new employees – only if every row is correct (otherwise nothing is saved)")
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('employee.import') and hasAuthority('employee.create')")
    public ResponseEntity<ApiResponse<ImportReport>> importFile(@RequestPart("file") MultipartFile file) {
        ImportReport report = importService.importFile(file);
        return ResponseEntity.ok(ApiResponse.success(report, report.imported()
                ? report.created() + " employees imported" : "Nothing imported – fix the problems and try again"));
    }

    private static ResponseEntity<byte[]> file(byte[] content, String filename) {
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(content);
    }
}
