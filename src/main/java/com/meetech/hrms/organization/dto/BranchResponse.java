package com.meetech.hrms.organization.dto;

import com.meetech.hrms.organization.entity.IndianState;

public record BranchResponse(
        Long id, String code, String name, String addressLine1, String addressLine2, String city,
        IndianState state, String stateName, String pincode, String timezone, boolean active, Long version) {
}
