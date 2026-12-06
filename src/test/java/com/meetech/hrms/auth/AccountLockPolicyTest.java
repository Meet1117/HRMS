package com.meetech.hrms.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import com.meetech.hrms.auth.entity.User;
import com.meetech.hrms.auth.service.AccountLockPolicy;
import com.meetech.hrms.support.MutableClock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccountLockPolicyTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-04-15T04:00:00Z"));
    private final AccountLockPolicy policy = new AccountLockPolicy(clock);
    private User user;

    @BeforeEach
    void setUp() {
        user = new User("emp0001", "rahul@example.com", "Rahul", "{bcrypt}hash");
    }

    @Test
    void shouldNotLock_beforeFifthFailure() {
        for (int i = 0; i < 4; i++) {
            assertThat(policy.recordFailure(user)).isFalse();
        }

        assertThat(policy.isLocked(user)).isFalse();
        assertThat(user.getFailedAttempts()).isEqualTo(4);
    }

    @Test
    void shouldLockFor15Minutes_onFifthFailure() {
        failTimes(4);

        boolean lockedNow = policy.recordFailure(user);

        assertThat(lockedNow).isTrue();
        assertThat(policy.isLocked(user)).isTrue();
        assertThat(user.getLockedUntil()).isEqualTo(Instant.parse("2026-04-15T04:15:00Z"));
        assertThat(policy.minutesRemaining(user)).isEqualTo(15);
    }

    @Test
    void shouldUnlockByItself_after15Minutes() {
        failTimes(5);

        clock.advance(Duration.ofMinutes(15));

        assertThat(policy.isLocked(user)).isFalse();
        assertThat(policy.minutesRemaining(user)).isZero();
    }

    @Test
    void shouldRoundRemainingTimeUp_toWholeMinutes() {
        failTimes(5);

        clock.advance(Duration.ofMinutes(14).plusSeconds(1));

        assertThat(policy.minutesRemaining(user)).isEqualTo(1);
    }

    @Test
    void shouldStartFreshCount_whenFailingAfterLockExpired() {
        failTimes(5);
        clock.advance(Duration.ofMinutes(16));

        boolean lockedNow = policy.recordFailure(user);

        assertThat(lockedNow).isFalse();
        assertThat(user.getFailedAttempts()).isEqualTo(1);
        assertThat(user.getLockedUntil()).isNull();
    }

    @Test
    void shouldClearCounterAndLock_whenUnlocked() {
        failTimes(5);

        policy.unlock(user);

        assertThat(user.getFailedAttempts()).isZero();
        assertThat(policy.isLocked(user)).isFalse();
    }

    private void failTimes(int times) {
        for (int i = 0; i < times; i++) {
            policy.recordFailure(user);
        }
    }
}
