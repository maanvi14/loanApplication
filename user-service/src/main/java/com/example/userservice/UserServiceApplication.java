package com.example.userservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
/*
 * Main entry point of the User Service microservice.
 *
 * @SpringBootApplication enables Spring Boot auto-configuration,component scanning, and configuration support.
 */
@EnableCaching //activates Spring's annotation-based caching mechanism. It allows Spring to intercept methods annotated with @Cacheable, @CachePut, and @CacheEvict.
@SpringBootApplication
public class UserServiceApplication {

    public static void main(String[] args) {

        // Starts the independent User Service application.
        SpringApplication.run(UserServiceApplication.class, args);
    }
}