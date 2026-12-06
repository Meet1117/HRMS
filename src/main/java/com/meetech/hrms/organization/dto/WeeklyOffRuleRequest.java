package com.meetech.hrms.organization.dto;

import java.time.DayOfWeek;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * @param shiftId     null = applies to the whole branch
 * @param weekNumbers which occurrences of the weekday in the month (1–5); empty = every week
 * @param version     required when updating
 */
public record WeeklyOffRuleRequest(
        @NotNull Long branchId,
        Long shiftId,
        @NotNull DayOfWeek dayOfWeek,
        @Size(max = 5) List<@NotNull @Min(1) @Max(5) Integer> weekNumbers,
        Long version) {
}
