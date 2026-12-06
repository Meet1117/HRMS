package com.meetech.hrms.employee.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Leave a field null to keep the stored value; send "" to clear it.
 */
public record StatutoryIdsRequest(
        @Pattern(regexp = "^$|^[A-Z]{5}[0-9]{4}[A-Z]$", message = "PAN looks like ABCDE1234F") String pan,
        @Pattern(regexp = "^$|^[2-9][0-9]{11}$", message = "Aadhaar has 12 digits") String aadhaar,
        @Pattern(regexp = "^$|^[A-Z][0-9]{7}$", message = "Passport looks like A1234567") String passport,
        LocalDate passportExpiry,
        @Pattern(regexp = "^$|^[0-9]{12}$", message = "UAN has 12 digits") String uan,
        @Pattern(regexp = "^$|^[0-9]{10,17}$", message = "ESIC number has 10–17 digits") @Size(max = 17) String esicNumber,
        Long version) {

    @Override
    public String toString() {
        return "StatutoryIdsRequest[pan=***, aadhaar=***, passport=***]";
    }
}
