package com.meetech.hrms.common.config;

import com.meetech.hrms.common.web.PageRoutes;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Pages are Thymeleaf templates rendered by the {@code *PageController} classes at clean URLs.
 * The old static-page URLs ({@code /login.html} …) permanently redirect to them, keeping the
 * query string – emailed invite/reset links ({@code /reset-password.html?token=…}) still work.
 */
@Configuration(proxyBeanMethods = false)
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        PageRoutes.LEGACY_PAGES.forEach((oldPath, newPath) -> registry.addRedirectViewController(oldPath, newPath)
                .setKeepQueryParams(true)
                .setStatusCode(HttpStatus.MOVED_PERMANENTLY));
    }
}
