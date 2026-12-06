package com.meetech.hrms;

import org.springframework.boot.SpringApplication;

/** Runs the app locally against a throw-away Testcontainers PostgreSQL (no docker compose needed). */
public class TestHrmsApplication {

    public static void main(String[] args) {
        SpringApplication.from(HrmsApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}
