package com.campushub;

/**
 * Bootstraps the CampusHub Spring Boot application.
 * This class is the entry point for the modular monolith backend.
 */
@org.springframework.boot.autoconfigure.SpringBootApplication
public class CampusHubApplication {

    /**
     * Starts the CampusHub application context.
     *
     * @param args command-line arguments passed to the JVM
     */
    public static void main(String[] args) {
        org.springframework.boot.SpringApplication.run(CampusHubApplication.class, args);
    }
}