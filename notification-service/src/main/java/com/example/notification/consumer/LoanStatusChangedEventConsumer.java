package com.example.notification.consumer;

// Imports the event DTO that represents the JSON message received from Kafka.
import com.example.notification.event.LoanStatusChangedEvent;

// Imports the repository responsible for tracking processed event IDs in MySQL.
import com.example.notification.repository.ProcessedEventRepository;

// Logging functionality to display received events and notifications.
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Provides the @KafkaListener annotation to subscribe to Kafka topics.
import org.springframework.kafka.annotation.KafkaListener;

// Marks this class as a Spring-managed component.
import org.springframework.stereotype.Component;

// Ensures that the database event claim and notification processing
// participate in the same database transaction.
import org.springframework.transaction.annotation.Transactional;

/*
 * KAFKA CONSUMER:
 *
 * This class acts as the consumer in the Kafka
 * Producer-Consumer / Publish-Subscribe Model.
 *
 * It listens for loan status events published by the
 * Loan Application Service and processes them to simulate
 * customer notifications.
 *
 * CONSUMER-SIDE IDEMPOTENCY:
 * This consumer uses ProcessedEventRepository to track event IDs
 * and prevent duplicate notification processing when Kafka
 * redelivers the same event.
 */
@Component
public class LoanStatusChangedEventConsumer {

    /*
     * LOGGER:
     * Creates a logger for this class to display event details.
     *
     * This helps monitor which Kafka messages have been received
     * and how the Notification Service has processed them.
     */
    private static final Logger logger =
            LoggerFactory.getLogger(LoanStatusChangedEventConsumer.class);

    /*
     * REPOSITORY DEPENDENCY:
     *
     * ProcessedEventRepository communicates with the processed_events
     * table in MySQL.
     *
     * It allows us to atomically claim an event ID before processing
     * the corresponding notification.
     */
    private final ProcessedEventRepository processedEventRepository;

    /*
     * CONSTRUCTOR INJECTION:
     *
     * Spring automatically provides the ProcessedEventRepository bean.
     * We store it so that the consumer can access database operations.
     */
    public LoanStatusChangedEventConsumer(
            ProcessedEventRepository processedEventRepository) {

        this.processedEventRepository = processedEventRepository;
    }

    /*
     * KAFKA LISTENER:
     *
     * @KafkaListener subscribes this method to the specified Kafka topic.
     *
     * Whenever a new message arrives:
     *
     * 1. Spring Kafka polls the Kafka broker in the background.
     * 2. It receives a message from the subscribed topic.
     * 3. Jackson deserializes the JSON message into a
     *    LoanStatusChangedEvent Java object.
     * 4. Spring Kafka invokes this method and passes the event object.
     *
     * Spring Kafka manages message consumption and method invocation
     * without requiring us to poll Kafka manually.
     *
     * TRANSACTION MANAGEMENT:
     *
     * @Transactional starts a database transaction for this method.
     *
     * If notification processing succeeds, the event claim is committed.
     * If a RuntimeException occurs, the event claim is rolled back.
     */
    @Transactional
    @KafkaListener(topics = "loan-status-changed")
    public void consumeLoanStatusChangedEvent(
            LoanStatusChangedEvent event) {

        /*
         * STEP 1: VALIDATE THE EVENT ID.
         *
         * Every logical event must have a unique eventId.
         * Without it, we cannot reliably identify duplicate deliveries.
         *
         * IllegalArgumentException is configured as non-retryable
         * in our Kafka error handler.
         */
        if (event == null
                || event.getEventId() == null
                || event.getEventId().isBlank()) {

            throw new IllegalArgumentException(
                    "Received loan status event with missing eventId"
            );
        }

        String eventId = event.getEventId();

        /*
         * STEP 2: LOG THE RECEIVED EVENT.
         *
         * Displays the event details received from Kafka,
         * including its unique event ID.
         */
        logger.info(
                "Received loan status event: eventId={}, loanId={}, userId={}, status={}",
                eventId,
                event.getLoanId(),
                event.getUserId(),
                event.getStatus()
        );

        /*
         * STEP 3: CLAIM THE EVENT ID IN MYSQL.
         *
         * claimEvent() attempts to insert the event ID into
         * the processed_events table.
         *
         * The event_id primary key enforces uniqueness.
         *
         * Return value:
         * 1 = New event successfully claimed.
         * 0 = Event ID already exists.
         */
        int claimed = processedEventRepository.claimEvent(eventId);

        /*
         * STEP 4: HANDLE DUPLICATE EVENTS.
         *
         * If the event ID already exists, it means this logical
         * event has previously been claimed and successfully processed.
         *
         * We skip notification processing to avoid sending
         * the same notification again.
         *
         * Returning normally allows the Kafka listener to complete
         * and the container to handle the offset acknowledgement.
         */
        if (claimed == 0) {

            logger.info(
                    "Duplicate event detected. Skipping notification processing. eventId={}",
                    eventId
            );

            return;
        }

        /*
         * STEP 5: PROCESS THE NEW EVENT.
         *
         * Only events successfully claimed in MySQL reach this section.
         */

        /*
         * TEMPORARY FAILURE CONDITION:
         *
         * If loanId = 999, deliberately throw an exception.
         *
         * This is used to test Kafka retry and Dead Letter Topic handling.
         *
         * Because this exception occurs inside the transactional method,
         * the event ID insertion is rolled back.
         *
         * Therefore, a Kafka retry can attempt to claim the event again.
         */
        if (event.getLoanId() != null
                && event.getLoanId().equals(999L)) {

            throw new RuntimeException(
                    "Simulated notification processing failure"
            );
        }

        /*
         * STEP 6: SIMULATE CUSTOMER NOTIFICATION.
         *
         * Uses the userId and message from the event to simulate
         * notifying the applicant about the loan application outcome.
         *
         * Currently, notification delivery is simulated through logs.
         * No actual email or SMS is sent.
         */
        logger.info(
                "Notification for user {}: {}",
                event.getUserId(),
                event.getMessage()
        );

        /*
         * SUCCESS:
         *
         * When this method completes successfully, Spring commits
         * the database transaction, including the processed event ID.
         *
         * If Kafka later redelivers this event, claimEvent() returns 0
         * and the consumer skips duplicate notification processing.
         */
        logger.info(
                "Event processed successfully. eventId={}",
                eventId
        );
    }
}

