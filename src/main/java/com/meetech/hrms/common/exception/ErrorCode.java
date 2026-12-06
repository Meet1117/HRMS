package com.meetech.hrms.common.exception;

/**
 * Every error code the API can return, in one place. Codes are stable strings the frontend may
 * rely on; the default message is used when the thrower does not give a more specific one.
 * Modules add their own codes here (e.g. {@code LEAVE_OVERLAP}) as they are built.
 */
public enum ErrorCode {

    // ---- Generic request errors (400) ----
    VALIDATION_FAILED("Some fields are invalid. Please check and try again."),
    MALFORMED_REQUEST("The request could not be read. Please check the data and try again."),
    INVALID_PARAMETER("A request parameter is missing or invalid."),

    // ---- Security (401 / 403) ----
    UNAUTHENTICATED("Please sign in to continue."),
    ACCESS_DENIED("You don't have permission to do this."),
    CSRF_TOKEN_INVALID("Your session could not be verified. Refresh the page and try again."),
    INVALID_CREDENTIALS("Invalid username or password."),
    ACCOUNT_LOCKED("Too many failed attempts. Try again in 15 minutes or reset your password."),
    SESSION_EXPIRED("Your session has ended. Please sign in again."),
    PASSWORD_CHANGE_REQUIRED("Please change your password to continue."),

    // ---- Roles & permissions (422) ----
    SYSTEM_ROLE_LOCKED("Super Admin always has every permission and can't be edited."),
    ROLE_CHANGE_NOT_ALLOWED("This role change isn't allowed."),
    LAST_SUPER_ADMIN("At least one active Super Admin must remain."),
    LAST_SETUP_ADMIN("At least one active account with Setup access must remain."),
    SETUP_ROLE_LOCKED("Administrator always has every page and Setup, so it can't be changed."),

    // ---- Password reset (422) ----
    INVALID_RESET_TOKEN("This reset link is invalid or has expired. Please request a new one."),

    // ---- Not found / method (404 / 405 / 415) ----
    RESOURCE_NOT_FOUND("The requested record was not found."),
    ENDPOINT_NOT_FOUND("This page or API does not exist."),
    METHOD_NOT_ALLOWED("This action is not supported here."),
    UNSUPPORTED_MEDIA_TYPE("This content type is not supported."),

    // ---- Conflicts (409) ----
    DUPLICATE_RESOURCE("This record already exists."),
    CONCURRENT_MODIFICATION("Someone else changed this record. Reload it and try again."),
    DATA_CONFLICT("This change conflicts with existing data."),

    // ---- Business rules (422) ----
    BUSINESS_RULE_VIOLATION("This action is not allowed."),

    // ---- Server (500) ----
    INTERNAL_ERROR("Something went wrong on our side. Please try again.");

    private final String defaultMessage;

    ErrorCode(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
