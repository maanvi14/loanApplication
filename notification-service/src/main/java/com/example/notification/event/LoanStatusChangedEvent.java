package com.example.notification.event;
/* Event DTO(Data Transfer Object)
 * Represents the loan status event received from Kafka.
 * Converts the incoming json event into a java object using jackson.
 * Provides event data to the notification service for processing.
 * This DTO mirrors the producer-side event structure while keeping both microservices independent of each other's java classes.
 */
public class LoanStatusChangedEvent {
    private Long loanId;
    private Long userId;
    private String status;
    private String message;

    /* No-argument constructor: Consumer side: Supports Json-to-Java object conversion.
     * When notification-service receives a json event from kafka, spring Kafka's json deserializer converts the json message into a java LoanStatusChangedEvent object.
     * It first creates an empty object using this no-argument constructor and then populates the object's fields with value from the json message.
     */
    public LoanStatusChangedEvent() {
    }

    //Parameterized Constructor: Used for manually creating event objects such as in unit tests.
    public LoanStatusChangedEvent(Long loanId, Long userId, String status, String message) {
        this.loanId = loanId;
        this.userId = userId;
        this.status = status;
        this.message = message;
    }

    /* Getters : Allow the consumer-side application to access the evnt data.
     * After json deserialization, the event object contains the loan Id, user Id, loan status and notification message.
     * The notification service uses these getters methods to retrieve the event details and process the corresponding notification.
     * eg: event.getUserId() -> retrieves the applicant's user Id.
     */
    public Long getLoanId() {
        return loanId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    /* Setters: Allow the consumer-side deserializer to populate event data.
     * Jackson calls these setter methods during JSON deserialization to assign the values received from Kafka to the object's private fields.
     */

    public void setLoanId(Long loanId) {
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
