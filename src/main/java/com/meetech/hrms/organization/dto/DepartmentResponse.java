package com.meetech.hrms.organization.dto;

/** @param parentName name of the parent department (null at the top level) */
public record DepartmentResponse(
        Long id, String code, String name, Long parentDepartmentId, String parentName, boolean active, Long version) {
}
