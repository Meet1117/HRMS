package com.meetech.hrms.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param username the account's username – the link goes to that account's email */
public record ForgotPasswordRequest(@NotBlank @Size(max = 150) String username) {
}
