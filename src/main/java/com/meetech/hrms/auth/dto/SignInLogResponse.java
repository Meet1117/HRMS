package com.meetech.hrms.auth.dto;

import java.time.Instant;

import com.meetech.hrms.auth.entity.SignInOutcome;

/**
 * One sign-in attempt in Setup → User Logs.
 *
 * @param userId    the account (null: unknown username, or the account was deleted since)
 * @param userAgent the browser's description of itself – the page shows it as "Chrome · macOS"
 */
public record SignInLogResponse(
        Long id, Instant occurredAt, Long userId, String username, String displayName, SignInOutcome outcome,
        String ipAddress, String userAgent) {
}
