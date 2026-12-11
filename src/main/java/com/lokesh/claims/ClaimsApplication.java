package com.lokesh.claims;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Insurance Claims Management System.
 * Run it, then open http://localhost:8080 for the dashboard
 * or http://localhost:8080/h2-console for the database.
 */
@SpringBootApplication
public class ClaimsApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClaimsApplication.class, args);
    }
}
