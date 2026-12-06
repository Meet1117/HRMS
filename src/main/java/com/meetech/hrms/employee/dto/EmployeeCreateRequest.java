package com.meetech.hrms.employee.dto;

import java.time.LocalDate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * A new employee: personal details + the job they join with.
 *
 * @param employeeCode optional – generated (EMP0001…) when empty
 * @param assignedUsername optional – username of the account (created in Setup → Users) this employee
 *                         signs in with; empty = no account yet
 * @param address / terms / emergency / background optional – can be filled in later on the employee page
 */
public record EmployeeCreateRequest(
        @Size(max = 20) @Pattern(regexp = "^[A-Za-z0-9-]*$", message = "Use letters, digits or -") String employeeCode,
        @NotNull @Valid PersonalDetails personal,
        @NotNull LocalDate joiningDate,
        LocalDate confirmationDate,
        @NotNull @Valid JobDetails job,
        @Size(max = 50) String assignedUsername,
        @Valid AddressDetails address,
        @Valid EmploymentTerms terms,
        @Valid EmergencyContact emergency,
        @Valid Background background) {
}
