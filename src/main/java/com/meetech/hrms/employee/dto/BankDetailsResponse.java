package com.meetech.hrms.employee.dto;

/** @param accountNumberMasked e.g. XXXXXXXX4321 – the full number only via the reveal endpoint */
public record BankDetailsResponse(
        String bankName, String accountHolderName, String accountNumberMasked, String ifsc, String bankBranch,
        Long version) {
}
