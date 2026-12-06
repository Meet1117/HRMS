package com.meetech.hrms.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BankDetailsRequest(
        @NotBlank @Size(max = 100) String bankName,
        @NotBlank @Size(max = 150) String accountHolderName,
        @NotBlank @Pattern(regexp = "^[0-9]{9,18}$", message = "Account number has 9–18 digits") String accountNumber,
        @NotBlank @Pattern(regexp = "^[A-Z]{4}0[A-Z0-9]{6}$", message = "IFSC looks like SBIN0001234") String ifsc,
        @Size(max = 100) String bankBranch,
        Long version) {

    @Override
    public String toString() {
        return "BankDetailsRequest[bankName=" + bankName + ", accountNumber=***]";
    }
}
