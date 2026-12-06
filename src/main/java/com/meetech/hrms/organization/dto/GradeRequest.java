package com.meetech.hrms.organization.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** @param version the version you loaded (required when updating; null when creating) */
public record GradeRequest(
        @NotBlank @Size(max = 20) @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Use letters, digits, - or _")
        String code,
        @NotBlank @Size(max = 100) String name,
        @NotNull @Min(0) @Max(999) Integer level,
        Long version) implements MasterDataRequest {
}
