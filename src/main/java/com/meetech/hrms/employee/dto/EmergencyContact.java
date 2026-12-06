package com.meetech.hrms.employee.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Whom to call in an emergency. */
public record EmergencyContact(
        @Size(max = 150) String name,
        @Size(max = 50) String relation,
        @Pattern(regexp = "^$|^\\+?[0-9][0-9 -]{6,13}$", message = "Enter a valid phone number") String phone) {
}
