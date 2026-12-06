package com.meetech.hrms.auth.service;

/** A new employee login needs its welcome email. The raw token never leaves memory ({@link #toString()} hides it). */
public record WelcomeInviteEvent(Long userId, String email, String displayName, String username, String rawToken) {

    @Override
    public String toString() {
        return "WelcomeInviteEvent[userId=" + userId + "]";
    }
}
