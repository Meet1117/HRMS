package com.meetech.hrms.auth.dto;

/**
 * A user account offered in the employee form's "User account" search.
 *
 * @param active false = deactivated (can still be assigned; it can't sign in until activated)
 */
public record AccountOptionResponse(Long id, String username, String displayName, String email, boolean active) {
}
