package com.meetech.hrms.common.config;

import java.util.Map;

import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Enables {@code @Async} (emails and notifications are sent in the background, after commit).
 * Spring Boot's executor picks up the {@link TaskDecorator}, which copies the logging MDC so
 * background log lines keep the request's traceId.
 */
@EnableAsync
@Configuration(proxyBeanMethods = false)
public class AsyncConfig {

    @Bean
    public TaskDecorator mdcTaskDecorator() {
        return task -> {
            Map<String, String> context = MDC.getCopyOfContextMap();
            return () -> {
                if (context != null) {
                    MDC.setContextMap(context);
                }
                try {
                    task.run();
                } finally {
                    MDC.clear();
                }
            };
        };
    }
}
