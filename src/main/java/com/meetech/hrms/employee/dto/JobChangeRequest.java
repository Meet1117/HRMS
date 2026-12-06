package com.meetech.hrms.employee.dto;

import java.time.LocalDate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.employee.entity.JobChangeType;

/**
 * A promotion, transfer, manager change… The {@code job} is the complete job from {@code effectiveFrom}.
 *
 * @param exitDate required when the new status is EXITED (last working day)
 * @param version  the employee version you loaded
 */
public record JobChangeRequest(
        @NotNull LocalDate effectiveFrom,
        @NotNull JobChangeType changeType,
        @Size(max = 500) String reason,
        @NotNull @Valid JobDetails job,
        LocalDate exitDate,
        @NotNull Long version) {
}
