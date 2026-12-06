package com.meetech.hrms.employee.dto;

import jakarta.validation.constraints.NotNull;

import com.meetech.hrms.employee.entity.EmployeeStatus;

/** The job fields (ids of organization masters, the manager's employee id, status). */
public record JobDetails(
        @NotNull Long branchId,
        @NotNull Long departmentId,
        @NotNull Long designationId,
        Long gradeId,
        Long shiftId,
        @NotNull Long employmentTypeId,
        Long reportingManagerId,
        @NotNull EmployeeStatus status) {
}
