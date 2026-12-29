package com.example.notification.repository;

import com.example.notification.entity.ProcessedEvent;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/*
 * GOAL: Provide database operations for tracking Kafka events processed by the Notification Service.
 * WHY: Kafka may deliver the same event multiple times, so we need to prevent duplicate event processing.
 * HOW: JpaRepository provides standard CRUD operations, while claimEvent() atomically attempts to insert an event ID into MySQL.
 */

@Repository // Registers this interface as a Spring Data repository for database access.
public interface ProcessedEventRepository
        extends JpaRepository<ProcessedEvent, String> { // Provides built-in CRUD operations for ProcessedEvent, whose primary key is a String.

    /*
     * GOAL: Claim an incoming Kafka event ID before processing its notification.
     * WHY: A separate existence check followed by an insert can cause race conditions when multiple consumers process the same event.
     * HOW: INSERT IGNORE attempts to insert the event ID, while the primary key prevents duplicate records.
     * RETURN: 1 = New event successfully inserted; 0 = Duplicate event ID or another ignored insertion.
     */

    @Modifying // Informs Spring Data JPA that this custom query modifies database records instead of retrieving them.
    @Transactional // Ensures the INSERT operation executes within a database transaction.
    @Query(value = """
            INSERT IGNORE INTO processed_events (event_id, processed_at)
            VALUES (:eventId, CURRENT_TIMESTAMP)
            """, nativeQuery = true) // Executes native MySQL SQL to insert the event ID and database-generated timestamp.
    int claimEvent(@Param("eventId") String eventId); // Binds the incoming event ID to the SQL parameter and returns the affected row count.
}
