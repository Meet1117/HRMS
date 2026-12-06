package com.meetech.hrms.organization.dto;

public record GradeResponse(Long id, String code, String name, int level, boolean active, Long version) {
}
