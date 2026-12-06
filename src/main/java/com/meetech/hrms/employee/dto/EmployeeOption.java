package com.meetech.hrms.employee.dto;

/** A current employee for pickers (reporting manager, HR manager). */
public record EmployeeOption(Long id, String code, String name, String designation) {
}
