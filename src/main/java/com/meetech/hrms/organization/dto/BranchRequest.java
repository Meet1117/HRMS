package com.meetech.hrms.organization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.meetech.hrms.organization.entity.IndianState;

/** @param version the version you loaded (required when updating; null when creating) */
public record BranchRequest(
        @NotBlank @Size(max = 20) @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Use letters, digits, - or _")
        String code,
        @NotBlank @Size(max = 100) String name,
        @Size(max = 200) String addressLine1,
        @Size(max = 200) String addressLine2,
        @Size(max = 100) String city,
        @NotNull IndianState state,
        @Pattern(regexp = "^[1-9][0-9]{5}$", message = "Enter a 6-digit PIN code") String pincode,
        @Size(max = 40) String timezone,
        Long version) implements MasterDataRequest {
}
