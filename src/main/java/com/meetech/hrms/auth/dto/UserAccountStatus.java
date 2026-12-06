package com.meetech.hrms.auth.dto;

/** Where an account stands, for the Setup → Users list and its Status filter. */
public enum UserAccountStatus {
    /** Can sign in. */
    ACTIVE,
    /** Created, but the person hasn't chosen a password yet (never signed in). */
    INVITED,
    /** Too many wrong passwords – locked for a while (an admin can unlock). */
    LOCKED,
    /** Switched off by an admin – cannot sign in. */
    INACTIVE
}
