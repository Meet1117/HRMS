package com.meetech.hrms.auth.dto;

/**
 * Which password email Setup → Users sent.
 *
 * @param kind  INVITATION (the account never chose a password) or RESET (a "reset your password" link)
 * @param email where it went
 */
public record PasswordEmailResponse(String kind, String email) {

    public static final String INVITATION = "INVITATION";
    public static final String RESET = "RESET";
}
