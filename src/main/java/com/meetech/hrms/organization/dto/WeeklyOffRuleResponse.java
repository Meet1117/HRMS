package com.meetech.hrms.organization.dto;

import java.time.DayOfWeek;
import java.util.List;

/** @param description human text, e.g. "2nd & 4th Saturday" or "Every Sunday" */
public record WeeklyOffRuleResponse(
        Long id, Long branchId, String branchName, Long shiftId, String shiftName, DayOfWeek dayOfWeek,
        List<Integer> weekNumbers, String description, boolean active, Long version) {
}
