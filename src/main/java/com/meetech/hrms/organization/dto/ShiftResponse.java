package com.meetech.hrms.organization.dto;

import java.time.LocalTime;

/**
 * @param crossesMidnight true for night shifts (end on the next day)
 * @param durationMinutes length of the shift
 * @param branchId        null = all branches
 */
public record ShiftResponse(
        Long id, String code, String name, Long branchId, String branchName,
        LocalTime startTime, LocalTime endTime, boolean crossesMidnight, int durationMinutes,
        int graceMinutes, int fullDayMinutes, int halfDayMinutes, boolean active, Long version) {
}
