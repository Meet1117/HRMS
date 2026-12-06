package com.meetech.hrms.employee.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import com.meetech.hrms.employee.entity.WorkMode;

/**
 * Terms that change without a dated job change.
 *
 * @param probationMonths  0–24 months
 * @param noticePeriodDays 0–365 days
 * @param hrManagerId      the HR person who looks after the employee (an employee id)
 */
public record EmploymentTerms(
        WorkMode workMode,
        @Min(0) @Max(24) Integer probationMonths,
        @Min(0) @Max(365) Integer noticePeriodDays,
        Long hrManagerId) {
}
