package com.meetech.hrms.organization.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * One active master for a drop-down (GET /{master}/options).
 *
 * @param branchId only for shifts: the branch the shift belongs to (omitted = every branch / not a shift)
 */
public record MasterOptionResponse(
        Long id,
        String code,
        String name,
        @JsonInclude(JsonInclude.Include.NON_NULL) Long branchId) {
}
