package com.example.loanapplication.event;
/* Month-3 Requirement
 * Publish LoanStatusChangedEvent from loan-application-service to a kafka topic so notification-service can consume it and process the loan status notification.
 */
import java.util.UUID;
public class LoanStatusChangedEvent {
    /*
     * Idempotency Scenario:
     * Kafka may redeliver the same loan-status event if the consumer crashes after processing it but before committing its offset.
     * The unique eventId helps the Notification Service identify and skip the duplicate event, preventing the customer from receiving duplicate notifications.
     */
    private String eventId; // Every new loan-status event receives a unique UUID.
    private Long loanId; // The notification service needs to know which loan application has changed it's status. It's the Unique ID of the loan application.
    private Long userId; // Identifies the user who should receive the notification. ID of the loan Applicant.
    private String status; // Status such as APPROVED or REJECTED. Communicates the outcome of the loan application.
    private String message; // A readable message describing the status change, it provides the notification content to be processed by notification-service.

    //When notification-service receives a JSON event from kafka, Spring Kafka's JSON deserializer needs to convert that JSON into a Java LoanStatusChangedEvent object.
    //It firsts create an empty object using this constructor(NO-argument constructor) then populates the object's fields with values from the JSON message.
    //No-argument Constructor: Consumer side: supports JSON-to-Java object conversion.
    public LoanStatusChangedEvent() {
    }

    //Used by loan-application-service to create an event with all required details before publishing it to kafka.
    //Parameterized Constructor: Producer side: creates the event with data.
    public LoanStatusChangedEvent(Long loanId, Long userId, String status, String message){
        this.eventId = UUID.randomUUID().toString();
        this.loanId = loanId;
        this.userId = userId;
        this.status = status;
        this.message = message;
    }

    /* Getters provide controlled access to the event's private fields, allowing the data to be serialized and used by other classes.
     * Getters: Allow the producer-side serializer to read event data.
     * The event data needs to be accessible to other components and to the JSON serializer when the event is published to kafka.
     * These getter methods return the values stored in the event object.
     * The notification-service can use them to identify the loan, user, status and notification message.
     */
     public String getEventId() { return eventId; }
     public Long getLoanId(){
         return loanId;
     }
     public Long getUserId(){ //can use using --> event.getUserId();
         return userId;
     }
     public String getStatus(){ //can use using --> event.getStatus();
         return status;
     }
     public String getMessage(){
         return message;
     }
    /* Setters: Allow the consumer-side deserializer to populate event data.
     * The consumer-side deserializer needs to populate the event object's private fields with data received from Kafka.
     *  Jackson calls these setter methods during JSON deserialization to assign JSON values to Java object fields.
     *  These methods allow Notification Service to access the complete event data after JSON-to-Java conversion.
     */
    public void setEventId(String eventId) { this.eventId = eventId; }
    public void setLoanId(Long loanId) { // Assigns the loan ID received from the Kafka JSON message.
        this.loanId = loanId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
