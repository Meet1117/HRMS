package com.meetech.hrms.auth.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.meetech.hrms.common.exception.ValidationException;

import org.springframework.stereotype.Component;

/**
 * Password rules (Coding Standards §11.1): 8–64 characters with at least one uppercase letter,
 * one lowercase letter, one number and one special character. The "not one of the last 3" rule
 * is checked in {@link PasswordService} because it needs the stored hashes.
 *
 * <p>The frontend shows the same rules as a live checklist (js/core/password-rules.js), but this
 * class is the authority.
 */
@Component
public class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    /** BCrypt only uses the first 72 bytes, so longer passwords would be silently truncated. */
    public static final int MAX_LENGTH = 64;

    public static final String RULES_MESSAGE = "Use 8–64 characters with an uppercase letter, a lowercase letter, "
            + "a number and a special character.";

    /** Returns the rules the password breaks (empty list = valid). */
    public List<String> violations(String password) {
        List<String> violations = new ArrayList<>();
        String value = password == null ? "" : password;
        if (value.length() < MIN_LENGTH) {
            violations.add("At least " + MIN_LENGTH + " characters");
        }
        if (value.length() > MAX_LENGTH) {
            violations.add("At most " + MAX_LENGTH + " characters");
        }
        if (value.chars().noneMatch(Character::isUpperCase)) {
            violations.add("An uppercase letter");
        }
        if (value.chars().noneMatch(Character::isLowerCase)) {
            violations.add("A lowercase letter");
        }
        if (value.chars().noneMatch(Character::isDigit)) {
            violations.add("A number");
        }
        if (value.chars().noneMatch(PasswordPolicy::isSpecial)) {
            violations.add("A special character");
        }
        return violations;
    }

    /** Throws a 400 with a field error on {@code fieldName} if the password breaks a rule. */
    public void check(String fieldName, String password) {
        if (!violations(password).isEmpty()) {
            throw new ValidationException(RULES_MESSAGE, Map.of(fieldName, RULES_MESSAGE));
        }
    }

    private static boolean isSpecial(int ch) {
        return !Character.isLetterOrDigit(ch) && !Character.isWhitespace(ch);
    }
}
