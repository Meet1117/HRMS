package com.meetech.hrms.common.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Component;

/**
 * Signs a user out of their sessions, e.g. after a password change or reset. Expired sessions get
 * 401 {@code SESSION_EXPIRED} on their next request.
 *
 * <p>The registry is in memory – fine for one app server. With several servers this moves to a
 * shared session store.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserSessionManager {

    private final SessionRegistry sessionRegistry;

    public void expireAllSessions(Long userId) {
        expireSessionsExcept(userId, null);
    }

    public void expireSessionsExcept(Long userId, String keepSessionId) {
        int expired = 0;
        for (SessionInformation session : sessionRegistry.getAllSessions(CurrentUser.key(userId), false)) {
            if (!session.getSessionId().equals(keepSessionId)) {
                session.expireNow();
                expired++;
            }
        }
        if (expired > 0) {
            log.info("Expired other sessions: userId={}, count={}", userId, expired);
        }
    }
}
