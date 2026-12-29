package com.example.notification.config;

// Marks this class as a Spring configuration class. It tells Spring that this class contains configuration instructions and bean definitions.
import org.springframework.context.annotation.Configuration;

// Registers the topic definition as a Spring-managed bean.
import org.springframework.context.annotation.Bean;

// NewTopic represents a Kafka topic definition. It specifies properties such as topic name, partitions and replicas.
import org.apache.kafka.clients.admin.NewTopic;

// TopicBuilder provides a convenient way to configure Kafka topic properties such as name and partition count.
import org.springframework.kafka.config.TopicBuilder;


/*
 * KAFKA TOPIC CONFIGURATION
 * GOAL: Define the Dead Letter Topic (DLT) for the Notification Service.
 * WHY: When a message cannot be processed even after all retry attempts, we need a separate Kafka topic to store that failed message.
 *
 * This helps us:
 * 1. Isolate failed messages from normal messages.
 * 2. Investigate the reason for processing failure.
 * 3. Reprocess failed messages after fixing the underlying issue.
 *
 * HOW: We use TopicBuilder to define the DLT's name, number of partitions
 * and replication factor.
 *
 * Spring Kafka's KafkaAdmin uses this topic definition to create the topic on the Kafka broker when the application starts, if it does not already exist.
 * In Kafka's broker server.properties: we can do auto.create.topics.enable=true This enables automatic topic creation when a client accesses a non-existent topic.
 * But we prefer explicit topic creation as in production we generally prefer defining topics explicitly  as we can specify the exact no. of partitions & replicas.
 */
@Configuration
public class KafkaTopicConfig {

    /*
     * DEAD LETTER TOPIC BEAN:
     * @Bean registers this NewTopic definition in the Spring application context.
     *
     * KafkaAdmin uses this definition to create the DLT on the Kafka broker.
     */
    @Bean
    public NewTopic loanStatusChangedDlt() {

        return TopicBuilder

                // Name of the Dead Letter Topic.
                // Failed messages from loan-status-changed will be published to loan-status-changed.DLT.
                .name("loan-status-changed.DLT")

                /*
                 * PARTITIONS:
                 * Creates 3 partitions to match the original topic: loan-status-changed.
                 * The default DeadLetterPublishingRecoverer preserves the original partition number when publishing to
                 * the DLT.
                 */
                .partitions(3)

                /*
                 * REPLICATION FACTOR:
                 * Creates one replica because our local Kafka setup currently has only one broker.
                 * In a production cluster with multiple brokers, a higher replication factor can be configured for better fault tolerance.
                 */
                .replicas(1)

                // Builds and returns the Kafka topic definition.
                .build();
    }
}
