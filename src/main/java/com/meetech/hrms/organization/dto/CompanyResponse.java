package com.meetech.hrms.organization.dto;

import com.meetech.hrms.organization.entity.IndianState;

public record CompanyResponse(
        Long id, String name, String legalName, String addressLine1, String addressLine2, String city,
        IndianState state, String pincode, String pan, String tan, String gstin, String pfCode, String esiCode,
        Long version) {
}
