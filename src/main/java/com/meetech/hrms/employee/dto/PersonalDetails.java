package com.meetech.hrms.employee.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.employee.entity.Gender;
import com.meetech.hrms.employee.entity.MaritalStatus;

/**
 * Personal + contact fields (editable directly; job fields change only through a job change).
 *
 * @param pseudoName     preferred name, e.g. "Raj"
 * @param alternatePhone a second number (any country)
 */
public record PersonalDetails(
        @NotBlank @Size(max = 100) String firstName,
        @Size(max = 100) String middleName,
        @NotBlank @Size(max = 100) String lastName,
        @NotNull Gender gender,
        @NotNull @Past LocalDate dateOfBirth,
        @Pattern(regexp = "^(A|B|AB|O)[+-]$", message = "Use A+, A-, B+, B-, AB+, AB-, O+ or O-") String bloodGroup,
        MaritalStatus maritalStatus,
        @Email @Size(max = 150) String personalEmail,
        @Email @Size(max = 150) String officialEmail,
        @Pattern(regexp = "^(\\+91)?[6-9][0-9]{9}$", message = "Enter a 10-digit Indian mobile number") String mobile,
        @Size(max = 100) String pseudoName,
        @Pattern(regexp = "^$|^\\+?[0-9][0-9 -]{6,13}$", message = "Enter a valid phone number") String alternatePhone) {
}
