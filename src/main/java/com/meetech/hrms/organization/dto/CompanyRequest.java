package com.meetech.hrms.organization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.organization.entity.IndianState;

/**
 * Company profile. Statutory numbers follow their official formats (upper-case).
 *
 * @param version required when the company already exists
 */
public record CompanyRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 200) String legalName,
        @Size(max = 200) String addressLine1,
        @Size(max = 200) String addressLine2,
        @Size(max = 100) String city,
        IndianState state,
        @Pattern(regexp = "^[1-9][0-9]{5}$", message = "Enter a 6-digit PIN code") String pincode,
        @Pattern(regexp = "^[A-Z]{5}[0-9]{4}[A-Z]$", message = "PAN looks like ABCDE1234F") String pan,
        @Pattern(regexp = "^[A-Z]{4}[0-9]{5}[A-Z]$", message = "TAN looks like ABCD12345E") String tan,
        @Pattern(regexp = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$",
                message = "GSTIN has 15 characters, e.g. 27ABCDE1234F1Z5") String gstin,
        @Size(max = 30) @Pattern(regexp = "^[A-Za-z0-9/-]*$", message = "Use letters, digits, / or -") String pfCode,
        @Size(max = 30) @Pattern(regexp = "^[A-Za-z0-9/-]*$", message = "Use letters, digits, / or -") String esiCode,
        Long version) {
}
