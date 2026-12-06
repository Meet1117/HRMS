package com.meetech.hrms.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

/** @param username the account's username (case-insensitive) – an email is not accepted */
public record LoginRequest(
        @Schema(example = "admin") @NotBlank @Size(max = 150) String username,
        @Schema(example = "********") @NotBlank @Size(max = 128) String password) {

    @Override
    public String toString() {
        return "LoginRequest[username=" + username + ", password=***]";
    }
}
