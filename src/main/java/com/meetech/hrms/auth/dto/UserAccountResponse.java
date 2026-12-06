package com.meetech.hrms.auth.dto;

import java.time.Instant;
import java.util.List;

/**
 * A user account as Setup → Users shows it. Never contains the password hash or lock details.
 *
 * @param setupAccess    whether the account's Setup role lets it open Setup
 * @param roles          software role codes (EMPLOYEE always included)
 * @param employeeId     the employee record the account is assigned to (null = none)
 * @param employeeLabel  "EMP0012 · Meet Patel" for that employee
 * @param version        send back when updating (optimistic locking)
 */
public record UserAccountResponse(
        Long id,
        String username,
        String email,
        String firstName,
        String lastName,
        String displayName,
        String phone,
        Long setupRoleId,
        String setupRoleName,
        boolean setupAccess,
        List<String> roles,
        UserAccountStatus status,
        boolean active,
        boolean locked,
        Long employeeId,
        String employeeLabel,
        Instant lastLoginAt,
        Long version) {
}
