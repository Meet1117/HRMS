package com.meetech.hrms.employee.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Education, experience, bio, skills, languages and licence.
 *
 * @param experienceYears work experience before joining, e.g. 3.5
 * @param skills          tags, e.g. ["Java", "SQL"]
 */
public record Background(
        @Size(max = 150) String qualification,
        @DecimalMin("0") @DecimalMax("60") @Digits(integer = 2, fraction = 1) BigDecimal experienceYears,
        @Size(max = 2000) String personalBio,
        @Size(max = 30) List<@NotBlank @Size(max = 50) String> skills,
        @Size(max = 15) List<@NotBlank @Size(max = 40) String> languages,
        @Size(max = 50) String licenseNumber,
        LocalDate licenseIssueDate,
        LocalDate licenseExpiryDate) {
}
