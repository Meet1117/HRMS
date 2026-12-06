package com.meetech.hrms.auth.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

import com.meetech.hrms.auth.entity.PasswordHistory;
import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.repository.PasswordHistoryRepository;
import com.meetech.hrms.common.exception.ValidationException;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Limit;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Sets a user's password: policy check, "not one of the last 3" check, hashing and history. */
@Service
@RequiredArgsConstructor
public class PasswordService {

    /** The new password may not equal the current one or the 2 before it (= the last 3). */
    public static final int PASSWORD_HISTORY_SIZE = 3;

    static final String REUSED_MESSAGE = "You can't reuse one of your last " + PASSWORD_HISTORY_SIZE + " passwords.";

    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final PasswordHistoryRepository passwordHistoryRepository;
    private final Clock clock;

    /**
     * Replaces the user's password and clears the "must change password" flag. Call inside a
     * transaction; the caller saves nothing else.
     *
     * @param fieldName the request field to attach validation errors to
     */
    public void setNewPassword(User user, String rawPassword, String fieldName) {
        passwordPolicy.check(fieldName, rawPassword);
        if (isRecentlyUsed(user, rawPassword)) {
            throw new ValidationException(REUSED_MESSAGE, Map.of(fieldName, REUSED_MESSAGE));
        }
        passwordHistoryRepository.save(new PasswordHistory(user, user.getPasswordHash()));
        user.changePasswordHash(passwordEncoder.encode(rawPassword), Instant.now(clock));
        user.setMustChangePassword(false);
    }

    public boolean matches(String rawPassword, String passwordHash) {
        return passwordEncoder.matches(rawPassword, passwordHash);
    }

    public String hash(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    private boolean isRecentlyUsed(User user, String rawPassword) {
        if (passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            return true;
        }
        return passwordHistoryRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(user.getId(), Limit.of(PASSWORD_HISTORY_SIZE - 1))
                .stream()
                .anyMatch(previous -> passwordEncoder.matches(rawPassword, previous.getPasswordHash()));
    }
}
