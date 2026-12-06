package com.meetech.hrms.auth.entity;

import java.time.Duration;

/** What a single-use emailed link is for, and how long it stays valid. */
public enum TokenPurpose {
    /** "Forgot password" link (Coding Standards §11.1: 30 minutes). */
    PASSWORD_RESET(Duration.ofMinutes(30)),
    /** Invitation for a new employee to choose their first password (decided in Step 4: 72 hours). */
    WELCOME(Duration.ofHours(72));

    private final Duration validity;

    TokenPurpose(Duration validity) {
        this.validity = validity;
    }

    public Duration validity() {
        return validity;
    }
}
