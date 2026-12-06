package com.meetech.hrms.auth.service;

/**
 * Published when a reset link must be emailed. Carries the raw token in memory only – it is
 * never stored or logged ({@link #toString()} hides it).
 */
public record PasswordResetRequestedEvent(Long userId, String email, String displayName, String rawToken) {

    @Override
    public String toString() {
        return "PasswordResetRequestedEvent[userId=" + userId + "]";
    }
}
