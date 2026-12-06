package com.meetech.hrms.auth.service;

import java.util.Map;

import com.meetech.hrms.auth.entity.TokenPurpose;
import com.meetech.hrms.common.config.HrmsProperties;
import com.meetech.hrms.common.notification.EmailService;
import com.meetech.hrms.common.web.PageRoutes;

import lombok.RequiredArgsConstructor;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Emails reset links and welcome invitations once the token is safely committed, in the background. */
@Component
@RequiredArgsConstructor
public class PasswordResetEmailListener {

    static final String SUBJECT = "Reset your HRMS password";

    private final EmailService emailService;
    private final HrmsProperties properties;

    static final String WELCOME_SUBJECT = "Welcome to HRMS – set your password";

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWelcomeInvite(WelcomeInviteEvent event) {
        emailService.send(event.email(), WELCOME_SUBJECT, "welcome", Map.of(
                "name", event.displayName(),
                "username", event.username(),                 // as set in Setup → Users (sign-in ignores case)
                "setPasswordUrl", properties.url(PageRoutes.RESET_PASSWORD + "?welcome=1&token=" + event.rawToken()),
                "validHours", TokenPurpose.WELCOME.validity().toHours()));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPasswordResetRequested(PasswordResetRequestedEvent event) {
        emailService.send(event.email(), SUBJECT, "password-reset", Map.of(
                "name", event.displayName(),
                "resetUrl", properties.url(PageRoutes.RESET_PASSWORD + "?token=" + event.rawToken()),
                "validMinutes", PasswordResetService.TOKEN_VALIDITY.toMinutes()));
    }
}
