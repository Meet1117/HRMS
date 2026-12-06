package com.meetech.hrms.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import com.meetech.hrms.auth.entity.User;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

/**
 * Account lock rules (Coding Standards §11.1): after {@value #MAX_FAILED_ATTEMPTS} wrong passwords
 * in a row the account is locked for 15 minutes, then unlocks by itself. A successful login or a
 * password reset clears the counter.
 */
@Component
@RequiredArgsConstructor
public class AccountLockPolicy {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final Clock clock;

    public boolean isLocked(User user) {
        return user.getLockedUntil() != null && Instant.now(clock).isBefore(user.getLockedUntil());
    }

    /** Whole minutes left (rounded up, at least 1) – for the "try again in N minutes" message. */
    public long minutesRemaining(User user) {
        if (!isLocked(user)) {
            return 0;
        }
        long seconds = Duration.between(Instant.now(clock), user.getLockedUntil()).toSeconds();
        return Math.max(1, (seconds + 59) / 60);
    }

    /**
     * Counts a wrong password. A lock that has already run out starts a fresh count.
     *
     * @return true if this attempt locked the account
     */
    public boolean recordFailure(User user) {
        if (user.getLockedUntil() != null && !isLocked(user)) {
            unlock(user);
        }
        int attempts = user.getFailedAttempts() + 1;
        user.setFailedAttempts(attempts);
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            user.setLockedUntil(Instant.now(clock).plus(LOCK_DURATION));
            return true;
        }
        return false;
    }

    public void unlock(User user) {
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
    }
}
