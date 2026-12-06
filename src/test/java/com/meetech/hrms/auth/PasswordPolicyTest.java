package com.meetech.hrms.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.meetech.hrms.auth.service.PasswordPolicy;
import com.meetech.hrms.common.exception.ValidationException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    @Test
    void shouldAccept_whenPasswordMeetsAllRules() {
        assertThat(policy.violations("Strong#Pass1")).isEmpty();
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource(delimiter = '|', value = {
        "Ab1#xyz        | At least 8 characters",
        "lowercase#123  | An uppercase letter",
        "UPPERCASE#123  | A lowercase letter",
        "NoNumbers#here | A number",
        "NoSpecial123   | A special character",
        "Has Space123   | A special character",
    })
    void shouldReportTheBrokenRule_whenPasswordIsWeak(String password, String expectedViolation) {
        assertThat(policy.violations(password)).contains(expectedViolation);
    }

    @Test
    void shouldReject_whenPasswordIsLongerThan64Characters() {
        String tooLong = "Aa1#" + "x".repeat(61);

        assertThat(policy.violations(tooLong)).containsExactly("At most 64 characters");
    }

    @Test
    void shouldReportEveryRule_whenPasswordIsNull() {
        assertThat(policy.violations(null)).hasSize(5);
    }

    @Test
    void shouldThrowWithFieldError_whenCheckFails() {
        assertThatThrownBy(() -> policy.check("newPassword", "weak"))
                .isInstanceOf(ValidationException.class)
                .satisfies(ex -> assertThat(((ValidationException) ex).getFieldErrors()).containsKey("newPassword"));
    }
}
