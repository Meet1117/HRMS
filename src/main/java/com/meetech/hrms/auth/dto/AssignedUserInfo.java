package com.meetech.hrms.auth.dto;

import java.util.List;

/**
 * The user account assigned to an employee, for other modules (never exposes the user entity).
 *
 * @param id       the account's id
 * @param username what the person signs in with
 * @param active   false when the account is deactivated
 * @param roles    names of its software roles, e.g. ["Employee", "Manager"]
 */
public record AssignedUserInfo(Long id, String username, String displayName, boolean active, List<String> roles) {
}
