/*
 * Bootstrap for the feature flags service.
 * Baseline Spring Boot app + Actuator to anchor the rest of the work.
 */
package com.acme.flags;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FlagsApplication {
    public static void main(String[] args) {
        SpringApplication.run(FlagsApplication.class, args);
    }
}