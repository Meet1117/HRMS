package com.meetech.hrms.auth.dto;

import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Create or edit a user account (Setup → Users).
 *
 * @param username    sign-in name, e.g. meet.patel or meet@gmail.com (stored lower-case)
 * @param email       where invitations and password links are sent
 * @param phone       optional contact number: digits, spaces, '-', optional leading '+'
 * @param setupRoleId the account's one Setup role
 * @param roles       software role codes (EMPLOYEE is always kept)
 * @param version     required when editing: the version you loaded
 */
public record UserAccountRequest(
        @NotBlank(message = "Enter the first name.") @Size(max = 50) String firstName,
        @Size(max = 50) String lastName,
        @NotBlank(message = "Enter the email address.") @Email(message = "Enter a valid email address.")
        @Size(max = 150) String email,
        @NotBlank(message = "Enter a username.")
        @Size(min = 3, max = 50, message = "Use 3 to 50 characters.")
        @Pattern(regexp = "^[A-Za-z0-9._@-]+$", message = "Use letters, digits and . _ - @ only.")
        String username,
        @Size(max = 20)
        @Pattern(regexp = "^\\+?[0-9][0-9 -]{6,17}[0-9]$", message = "Enter a valid contact number.")
        String phone,
        @NotNull(message = "Choose a Setup role.") Long setupRoleId,
        @NotNull @Size(max = 10) Set<@NotBlank @Size(max = 30) String> roles,
        Long version) {
}
