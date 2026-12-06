package com.meetech.hrms.employee.dto;

import java.time.Instant;
import java.time.LocalDate;

import com.meetech.hrms.employee.entity.EmployeeStatus;
import com.meetech.hrms.employee.entity.JobChangeType;

public record JobHistoryResponse(
        Long id, LocalDate effectiveFrom, JobChangeType changeType, String reason,
        String branchName, String departmentName, String designationName, String gradeName, String shiftName,
        String employmentTypeName, String reportingManagerName, EmployeeStatus status, Instant recordedAt) {
}
