package com.meetech.hrms.employee.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * A postal address. In India {@code state} is an IndianState code (e.g. MAHARASHTRA) and
 * {@code postalCode} a 6-digit PIN; abroad both are free text. Empty country = India.
 */
public record AddressDto(
        @Size(max = 200) String line1,
        @Size(max = 200) String line2,
        @Size(max = 200) String line3,
        @Size(max = 100) String city,
        @Size(max = 60) String state,
        @Size(max = 60) String country,
        @Size(max = 10) @Pattern(regexp = "^$|^[A-Za-z0-9 -]{3,10}$", message = "Enter a valid postal code") String postalCode) {
}
