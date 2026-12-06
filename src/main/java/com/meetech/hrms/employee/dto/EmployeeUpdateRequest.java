package com.meetech.hrms.employee.dto;

import java.time.LocalDate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Edit of everything except the job (job fields change through a dated job change). A section sent as
 * null is left as it is, so a page tab can save just its own part with the rest it loaded.
 *
 * @param assignedUsername username of the account this employee signs in with (created in Setup → Users);
 *                         empty = no account – an account assigned before is unassigned
 * @param hrRemarks        internal HR notes (null = keep, "" = clear)
 * @param version          the version you loaded
 */
public record EmployeeUpdateRequest(
        @NotNull @Valid PersonalDetails personal,
        @NotNull LocalDate joiningDate,
        LocalDate confirmationDate,
        @Size(max = 50) String assignedUsername,
        @Valid AddressDetails address,
        @Valid EmploymentTerms terms,
        @Valid EmergencyContact emergency,
        @Valid Background background,
        @Size(max = 2000) String hrRemarks,
        @NotNull Long version) {
}
