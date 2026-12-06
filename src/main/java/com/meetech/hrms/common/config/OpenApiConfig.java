package com.meetech.hrms.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI metadata. Swagger is enabled only in the dev profile. */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    @Bean
    public OpenAPI hrmsOpenApi() {
        return new OpenAPI().info(new Info()
                .title("HRMS API")
                .version("v1")
                .description("Internal HRMS REST API. All endpoints live under /api/v1."));
    }
}
