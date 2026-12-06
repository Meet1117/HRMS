package com.meetech.hrms.employee.dto;

import com.meetech.hrms.employee.entity.EmployeeStatus;

/**
 * Employee list / export filter. All parts optional.
 *
 * @param search name, preferred name, code, email or mobile contains
 * @param status CURRENT (everyone not exited), an {@link EmployeeStatus} name, or null for all
 */
public record EmployeeFilter(String search, String status, Long branchId, Long departmentId, Long designationId,
                             Long employmentTypeId) {

    public static final String CURRENT = "CURRENT";
    /** Accepted values of {@code status}, for request validation. */
    public static final String STATUS_PATTERN = "^(CURRENT|ACTIVE|PROBATION|NOTICE_PERIOD|EXITED)$";

    public static EmployeeFilter current() {
        return new EmployeeFilter(null, CURRENT, null, null, null, null);
    }
}
