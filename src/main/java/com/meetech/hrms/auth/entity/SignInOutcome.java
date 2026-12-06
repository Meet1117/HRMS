package com.meetech.hrms.auth.entity;

/** How a sign-in attempt ended (Setup → User Logs). */
public enum SignInOutcome {
    /** Signed in. */
    SUCCESS,
    /** Right account, wrong password (the fifth one in a row locks the account). */
    WRONG_PASSWORD,
    /** Refused: the account is locked after too many wrong passwords. */
    LOCKED,
    /** Refused: the account is deactivated. */
    INACTIVE,
    /** No account has this username. */
    UNKNOWN_ACCOUNT
}
