package com.meetech.hrms.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

import com.meetech.hrms.auth.entity.PasswordResetToken;
import com.meetech.hrms.auth.entity.TokenPurpose;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.repository.PasswordResetTokenRepository;
import com.meetech.hrms.auth.repository.UserRepository;
import com.meetech.hrms.common.exception.BusinessException;
import com.meetech.hrms.common.exception.ErrorCode;
import com.meetech.hrms.common.security.UserSessionManager;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Forgot / reset password (Coding Standards §11.1): random token, stored only as a SHA-256 hash,
 * single use, valid for 30 minutes. The response never reveals whether an account exists.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    public static final Duration TOKEN_VALIDITY = TokenPurpose.PASSWORD_RESET.validity();
    /** Stops one account's mailbox being flooded: at most one new link per minute. */
    static final Duration RESEND_COOLDOWN = Duration.ofMinutes(1);
    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordService passwordService;
    private final AccountLockPolicy accountLockPolicy;
    private final UserSessionManager userSessionManager;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    /** Creates a reset link and emails it (after commit). Silently does nothing for unknown accounts. */
    @Transactional
    public void requestReset(String identifier) {
        User user = userRepository.findByUsername(User.normalize(identifier))
                .filter(User::isActive)
                .orElse(null);
        if (user == null) {
            log.info("Password reset requested for an unknown or inactive account");
            return;
        }
        Instant now = Instant.now(clock);
        List<PasswordResetToken> openTokens = tokenRepository.findUsableByUserId(user.getId(), now);
        boolean sentRecently = openTokens.stream()
                .anyMatch(token -> token.getCreatedAt().isAfter(now.minus(RESEND_COOLDOWN)));
        if (sentRecently) {
            log.info("Password reset skipped, link sent less than a minute ago: userId={}", user.getId());
            return;
        }
        openTokens.forEach(token -> token.markUsed(now));   // only the newest link works

        String rawToken = newToken(user, TokenPurpose.PASSWORD_RESET, now);
        eventPublisher.publishEvent(
                new PasswordResetRequestedEvent(user.getId(), user.getEmail(), user.getDisplayName(), rawToken));
        log.info("Password reset link created: userId={}", user.getId());
    }

    /**
     * Invites a new employee to choose their first password (link valid 72 hours, single use).
     * Any older open links of the user stop working. The email goes out after commit.
     */
    @Transactional
    public void sendWelcomeInvite(User user) {
        Instant now = Instant.now(clock);
        tokenRepository.findUsableByUserId(user.getId(), now).forEach(token -> token.markUsed(now));
        String rawToken = newToken(user, TokenPurpose.WELCOME, now);
        eventPublisher.publishEvent(new WelcomeInviteEvent(user.getId(), user.getEmail(), user.getDisplayName(),
                user.getUsername(), rawToken));
        log.info("Welcome invitation created: userId={}", user.getId());
    }

    /**
     * Emails a "reset your password" link to an account that already has a password (Setup → Users).
     * Older open links stop working; no resend cooldown – an administrator asked for it.
     */
    @Transactional
    public void sendResetLink(User user) {
        Instant now = Instant.now(clock);
        tokenRepository.findUsableByUserId(user.getId(), now).forEach(token -> token.markUsed(now));
        String rawToken = newToken(user, TokenPurpose.PASSWORD_RESET, now);
        eventPublisher.publishEvent(
                new PasswordResetRequestedEvent(user.getId(), user.getEmail(), user.getDisplayName(), rawToken));
        log.info("Password reset link sent by an administrator: userId={}", user.getId());
    }

    private String newToken(User user, TokenPurpose purpose, Instant now) {
        String rawToken = newRawToken();
        tokenRepository.save(new PasswordResetToken(user, sha256(rawToken), now.plus(purpose.validity()), purpose));
        return rawToken;
    }

    /**
     * Sets a new password using an emailed token. Also unlocks the account and signs the user out
     * everywhere. If the new password is rejected, the token stays usable.
     */
    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        Instant now = Instant.now(clock);
        PasswordResetToken token = tokenRepository.findByTokenHash(sha256(rawToken))
                .filter(candidate -> candidate.isUsable(now))
                .filter(candidate -> candidate.getUser().isActive())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_RESET_TOKEN, null));
        User user = token.getUser();

        passwordService.setNewPassword(user, newPassword, "newPassword");
        token.markUsed(now);
        accountLockPolicy.unlock(user);
        userSessionManager.expireAllSessions(user.getId());
        log.info("Password reset completed: userId={}", user.getId());
    }

    private String newRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}
