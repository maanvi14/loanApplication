package com.example.notification.config;
//Goal: To configure error handling for the kafka consumer. If the notification-service fails to process a message, this configuration retries processing and if all attempts fails it publishes the message to the Dead Letter Topic(DLT).

//marks this class as a spring configuration class, it tells spring that this class contains configs instructions and bean definitions for the application.
import org.springframework.context.annotation.Configuration;

//registers the object returned by a method as a spring bean, spring manages this object and makes it available for other application components, including kafka listener.
import org.springframework.context.annotation.Bean;

//KafkaTemplate is used to publish messages to Kafka topics, here it is used by the recoverer to publish failed messages to the DLT.
import org.springframework.kafka.core.KafkaTemplate;

//DefaultErrorHandler handles exceptions that occur while processing messages inside a Kafka consumer.
import org.springframework.kafka.listener.DefaultErrorHandler;

//DeadLetterPublishingRecoverer publishes a failed message to a Dead Letter Topic (DLT) after all retry attempts fail.
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;

// Provides exponential backoff with a fixed maximum retry count.
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

@Configuration
public class KafkaConsumerConfig {

    /*@Bean tells spring to execute this method and register the returned DefaultErrorHandler object in the spring application context.
     * The error handler must be registered as a spring-managed object so that the spring kafka listener infra can use it handle consumer processing failures.
     * KafkaTemplate is injected by spring because the  DeadLetterPublishingRecoverer needs it to publish failed msgs to the DLT.
     */
    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<String, Object> kafkaTemplate) {
        /* Dead Letter Publishing Recoverer
         * It creates a recovery mechanism that publishes msgs to separate DLT after all retry attempts have been exhausted.
         * Original Topic : loan-status-changed
         * Dead Letter Topic : loan-status-changed.DLT
         * KafkaTemplate is used to perform this publishing operation.
         */
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);

        /* Exponential Backoff with max retries
         * Configures a retry policy where waiting time increases exponentially after each failed attempt, up to a fixed no. of retries.
         * Initial attempt : Runs immediately(0s delay)
         * Retry 1: waits 1000ms(1s)
         * Retry 2: waits 2000ms(2s) as ( 1000ms * 2.0 = 2 s)
         * total attempts = 1 initial attempt + 2 retries = 3 attempts.
         * if all 3 attempts fail, the msg is routed to Dead Letter Topic(DLT).
         */
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(2);
        // Sets the initial waiting time before the first retry to 1000ms (1 second).
        backOff.setInitialInterval(1000L);

        // Doubles the waiting time after each failed retry (1s -> 2s).
        backOff.setMultiplier(2.0);

        // Sets the maximum delay ceiling between any two retries to 2000ms (2 seconds).
        // Prevents unbounded waiting times.
        backOff.setMaxInterval(2000L);

        /*
         * Default error handler -
         * Combines the exponential retry policy and DLT recovery mechanism.
         */
        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(recoverer, backOff);

        /*
         * 4. NON-RETRYABLE EXCEPTIONS (FAIL-FAST RULE):
         *
         * Permanent errors caused by bad data, missing fields, or corrupt JSON cannot be fixed by retrying the exact same message.
         *
         * Messages throwing any of these exceptions skip all retries  and go straight to the .DLT topic.
         */
        errorHandler.addNotRetryableExceptions(
                IllegalArgumentException.class // Invalid loan status, negative amount, or bad enum value
        );

        return errorHandler;
    }
}
