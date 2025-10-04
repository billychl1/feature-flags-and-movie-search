/*
 * Skeleton app for movie service; built after flags service baseline.
 * Initially only search endpoint; flags integration added subsequently.
 */
package com.acme.movies;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MoviesApplication {
    public static void main(String[] args) {
        SpringApplication.run(MoviesApplication.class, args);
    }
}