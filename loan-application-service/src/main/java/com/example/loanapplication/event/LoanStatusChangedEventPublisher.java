package com.example.loanapplication.event;
/* Provides KafkaTemplate from Spring Kafka.
 * Loan Application Service needs to send loan status events to Kafka.
 * KafkaTemplate provides the send() method to publish messages to a Kafka topic. Spring provides its configured bean through DI.
 */
import org.springframework.kafka.core.KafkaTemplate;

import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/* Month-3 Requirement: Modify loan-application-service to publish LoanStatusChangedEvent to a kafka topic so notification-service can consume and process it.
 * Responsibility: This class implements the PRODUCER side of Kafka communication.
 * It sends loan status change events to kafka without directly calling the notification-service.
 */

/* what :@Service marks this class as a Spring-managed bean.
 * why: We want Spring to manage this publisher and make it available for dependency injection into other classes.
 * how:  Component scanning detects this annotation and registers an instance of this class in the Spring IoC container.
 */
@Service
public class LoanStatusChangedEventPublisher {
    /* What: KafkaTemplate is spring Kafka's component for sending messages.
     * Why: This publisher needs KafkaTemplate to communicate with the Kafka broker and publish loan status events.
     * How: KafkaTemplate<String, LoanStatusChangedEvent>
     - Here, String -> represents The type of message key so KEY and LoanStatusChangedEvent -> The type of message value ie VALUE.
     * The Json Serializer coverts the Java Event object into json before it is published.
     *  WHY FINAL?
     *  KafkaTemplate is a required dependency of this publisher class.
     *  We initialize it through constructor injection when the object is created.
     *  Using final ensures that the dependency reference cannot be reassigned to another KafkaTemplate object after initialization.
     * However, we can still use the same KafkaTemplate object repeatedly to publish multiple loan status events to Kafka.
     */
    private final KafkaTemplate<String, LoanStatusChangedEvent> kafkaTemplate;


    /* What: Defines the name of the kafka topic.
     * Why: The producer needs a destination where it can publish events.
     * How: KafkaTemplate uses this topic name in it's send() method.
     * static: the constant belongs to the class, not individual objects
     * final: It's value cannot be changed after initialization.
     */
    private static final String TOPIC = "loan-status-changed";

    /* CONSTRUCTOR INJECTION (DEPENDENCY INJECTION):
     * LoanStatusChangedEventPublisher needs KafkaTemplate to send loan status events to Kafka.
     * Instead of manually creating and managing the KafkaTemplate object ourselves, we let spring provide it's already configured bean.
     * It's purpose here is to receive the dependency required by this class.
     * - Spring's KafkaTemplate is a generic class.It accepts 2 type parameters: KafkaTemplate<KeyType, ValueType>
     * - KafkaTemplate is Spring Kafka's class used to send messages.
     * - String represents the data type of the Kafka message key.
     * - LoanStatusChangedEvent represents the data type of the message value.
     */
    /* HOW DOES SPRING HANDLE IT?
     * - @Service registers this publisher as a Spring-managed bean.
     * - Spring detects the constructor and identifies its required dependency.
     * - It finds the configured KafkaTemplate bean in its IoC container.
     * - It passes that object into the constructor (Dependency Injection).
     * - The constructor assigns the received object to the instance variable.
     */
    /* @Autowired is not required because this class has only one constructor, and Spring automatically uses it for dependency injection.
     * @Autowired is optional on a single constructor.
     */
    public LoanStatusChangedEventPublisher(KafkaTemplate<String, LoanStatusChangedEvent> kafkaTemplate){
        this.kafkaTemplate = kafkaTemplate; //take the kafkaTemplate object that spring gives me through the constructor and store it in my class-level variable so i can use it whenever i need to publish an event. Assignment stores the injected KafkaTemplate object in the instance variable so other methods can use it.
        //this.kafkaTemplate = class-level variable & kafkaTemplate = Constructor parameter.
    }

    /*
     * PUBLISH EVENT METHOD:
     * WHY: After a loan application is approved or rejected, the Loan Service needs to send this status information to Kafka so that the separate Notification Service can receive it and process a notification.
     *
     * HOW:
     * 1. Receives the LoanStatusChangedEvent object containing loanId, userId, status and message.
     * 2. Calls kafkaTemplate.send() to send the event to Kafka.
     * 3. Passes the topic name to specify where the message should go.
     * 4. Passes loanId as the message key to identify the loan.
     * 5. Passes the event object as the message value (actual data).
     * event contains eventId, loanId, userId, status and message.
     * The configured JSON serializer converts the Java event object into JSON before Kafka receives the message.
     */
    public void publishEvent(LoanStatusChangedEvent event) {
        // Publish the loan-status event asynchronously to Kafka.
        CompletableFuture<?> publishResult = kafkaTemplate.send(
                TOPIC,                              // Kafka topic receiving the event
                String.valueOf(event.getLoanId()),  // Message key (Loan ID)
                event                               // Message value (Event data)
        );
        /*
         * Observe the asynchronous publishing result.
         *
         * SUCCESS:
         * Kafka acknowledged the record. Log its event ID, partition and offset.
         *
         * FAILURE:
         * Publishing failed. Log the event ID and error for investigation.
         */
        publishResult.whenComplete((result, exception) -> {

            if (exception != null) {
                System.err.println(
                        "Kafka publishing failed. Event ID: "
                                + event.getEventId()
                                + ", Loan ID: " + event.getLoanId()
                                + ", Error: " + exception.getMessage()
                );

            }
            else {
                System.out.println(
                        "Kafka publishing successful. Event ID: "
                                + event.getEventId()
                                + ", Loan ID: " + event.getLoanId()
                );
            }
        });
    }
}
