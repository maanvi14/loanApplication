package com.example.userservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/*
 * Main entry point of the User Service microservice.
 *
 * @SpringBootApplication enables Spring Boot auto-configuration,component scanning, and configuration support.
 */
@SpringBootApplication
public class UserServiceApplication {

    public static void main(String[] args) {

        // Starts the independent User Service application.
        SpringApplication.run(UserServiceApplication.class, args);
    }
}