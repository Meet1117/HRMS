package com.meetech.hrms.employee.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The employee leaves: status → Exited, the account is deactivated.
 *
 * @param exitDate the last working day (today or earlier)
 * @param version  the version you loaded
 */
public record ExitRequest(
        @NotNull(message = "Enter the last working day.") LocalDate exitDate,
        @NotBlank(message = "Enter the reason for leaving.") @Size(max = 500) String exitReason,
        @NotNull Long version) {
}
