package com.example.notification.consumer;

//imports the event dto that represents the JSON message received from kafka.
import com.example.notification.event.LoanStatusChangedEvent;

//logging functionality to display received events & notifications
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

//Provides the @KafkaListener annotation to subscribe to Kafka topics.
import org.springframework.kafka.annotation.KafkaListener;

//Marks this class as a Spring-managed component so Spring can detect and register it.
import org.springframework.stereotype.Component;

/* KAFKA CONSUMER:
 * This class acts as the consumer in the Kafka Producer-Consumer or Publish-Subscribe Model.
 * It listens for loan status events published by the Loan Application Service and processes them to simulate customer notifications.
 */
@Component
public class LoanStatusChangedEventConsumer {

    /* LOGGER: creates a logger for this class to display event details in the console.
     * This helps us to monitor which kafka messages have been received and how the notification service has processed them.
     */
    private static final Logger logger = LoggerFactory.getLogger(LoanStatusChangedEventConsumer.class);

    /* KAFKA LISTENER:
     * @KafkaListener subscribes the consumeLoanStatusChangedEvent() method to the specified kafka topic.
     * Whenever a new message arrives:
     * 1.Spring Kafka polls the kafka broker in the background.
     * 2.Receives the message from the subscribed topic.
     * 3.Jackson deserializer converts the JSON message into a java event(LoanStatusChangedEvent object) object.
     * 4.Spring kafka automatically invokes consumeLoanStatusChangedEvent() and passes the event object as an argument.
     *
     * Spring Kafka manages message consumption & method invocation without requiring us to poll kafka manually.
     */
    @KafkaListener(topics = "loan-status-changed")
    public void consumeLoanStatusChangedEvent(LoanStatusChangedEvent event) {
        //spring automatically picks up the consumer group ID from application.properties.

        /* EVENT PROCESSING:
         * 1. First logger.info() logs the received event details.
         * 2. Second logger.info() simulates a customer notification.
         *
         * Currently, notification delivery is simulated through console logs.
         */
        //Displays the details of the event received from Kafka.
        logger.info("Received loan status event: loanId={}, userId={}, status={}",
                event.getLoanId(),
                event.getUserId(),
                event.getStatus());

        //Simulates processing a customer notification.
        //Notification Simulation: Uses the UserId and message from the event to simulate notifying the applicant about the loan application outcome.
        logger.info("Notification for user {}: {}",
                event.getUserId(),
                event.getMessage());
    }
}
