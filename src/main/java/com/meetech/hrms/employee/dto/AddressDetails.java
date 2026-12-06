package com.meetech.hrms.employee.dto;

import jakarta.validation.Valid;

/**
 * Current and permanent address.
 *
 * @param permanentSameAsCurrent ticked = the permanent address is the current one ({@code permanent} ignored)
 */
public record AddressDetails(
        @Valid AddressDto current,
        boolean permanentSameAsCurrent,
        @Valid AddressDto permanent) {
}
