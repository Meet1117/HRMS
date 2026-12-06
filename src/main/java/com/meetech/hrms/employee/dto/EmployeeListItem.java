package com.meetech.hrms.employee.dto;

import java.time.LocalDate;

import com.meetech.hrms.employee.entity.EmployeeStatus;

/**
 * One row of the employee list.
 *
 * @param accountStatus NONE (no account assigned), ACTIVE or INACTIVE
 */
public record EmployeeListItem(
        Long id, String employeeCode, String fullName, String pseudoName, String officialEmail, String mobile,
        String designationName, String departmentName, String branchName, String employmentTypeName,
        String reportingManagerName, LocalDate joiningDate, EmployeeStatus status, String accountStatus) {

    public static final String NO_ACCOUNT = "NONE";
}
