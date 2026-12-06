package com.meetech.hrms.employee.dto;

import java.time.LocalDate;

/** Masked values only (XXXXX1234F, XXXX-XXXX-1234); full values via the reveal endpoint. */
public record StatutoryIdsResponse(
        String panMasked, String aadhaarMasked, String passportMasked, LocalDate passportExpiry, String uan,
        String esicNumber, Long version) {
}
