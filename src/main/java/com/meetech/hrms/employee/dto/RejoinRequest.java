package com.meetech.hrms.employee.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.employee.entity.EmployeeStatus;

/**
 * An exited employee comes back: status → Active or Probation, the account is activated again.
 *
 * @param rejoinDate the first day back (today or earlier, after the last working day)
 * @param status     ACTIVE or PROBATION
 * @param version    the version you loaded
 */
public record RejoinRequest(
        @NotNull(message = "Enter the date they re-joined.") LocalDate rejoinDate,
        @NotNull EmployeeStatus status,
        @Size(max = 500) String reason,
        @NotNull Long version) {
}
