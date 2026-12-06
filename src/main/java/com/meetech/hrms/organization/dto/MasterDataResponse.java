package com.meetech.hrms.organization.dto;

/** Designations, employment types: just code + name. */
public record MasterDataResponse(Long id, String code, String name, boolean active, Long version) {
}
