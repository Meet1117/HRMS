package com.meetech.hrms.common.config;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import com.meetech.hrms.common.security.CurrentUser;
import com.meetech.hrms.common.security.SecurityUtils;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Fills created/updated audit columns on every entity extending {@code BaseEntity}. */
@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing(auditorAwareRef = "auditorAware", dateTimeProviderRef = "auditingDateTimeProvider")
public class JpaAuditingConfig {

    /** The logged-in user's id; empty for anonymous/system actions (e.g. forgot-password, startup). */
    @Bean
    public AuditorAware<Long> auditorAware() {
        return () -> SecurityUtils.currentUser().map(CurrentUser::id);
    }

    /** Uses the shared {@link Clock} so audit timestamps are testable. */
    @Bean
    public DateTimeProvider auditingDateTimeProvider(Clock clock) {
        return () -> Optional.of(Instant.now(clock));
    }
}
