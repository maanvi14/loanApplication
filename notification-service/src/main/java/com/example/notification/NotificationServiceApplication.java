package com.example.notification;

// Starts the Spring Boot application.
import org.springframework.boot.SpringApplication;

// Enables Spring Boot auto-configuration and component scanning.
import org.springframework.boot.autoconfigure.SpringBootApplication;

/*
 * MAIN APPLICATION CLASS:
 * NotificationServiceApplication is the entry point of the Notification Service.
 *
 * This microservice independently consumes loan status events from Kafka and processes them to simulate customer notifications.
 */
@SpringBootApplication
public class NotificationServiceApplication {

    /*
     * MAIN METHOD:
     * The JVM executes this method when the application starts.
     *
     * SpringApplication.run():
     * - Initializes the Spring application context.
     * - Performs component scanning to discover Spring-managed components.
     * - Applies automatic configuration based on the dependencies.
     * - Starts the application and its configured infrastructure.
     */
    public static void main(String[] args) {

        // Bootstrap and start the Notification Service.
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
