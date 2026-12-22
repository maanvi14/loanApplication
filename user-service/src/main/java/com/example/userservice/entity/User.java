
package com.example.userservice.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.io.Serializable;
/*
 * ENTITY CLASS:
 *
 * Represents a User in the User Service microservice.
 *
 * JPA maps this Java class to the "users" table in the user_db database.
 */
@Entity
@Table(name = "users")
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    // Primary key; MySQL automatically generates its value.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // User's full name.
    @Column(nullable = false)
    private String name;

    // User's email address.
    @Column(nullable = false, unique = true)
    private String email;

    // Maps this Java field to the phone_number database column.
    @Column(name = "phone_number")
    private String phoneNumber;

    // Automatically stores the date and time when the record is created.
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    /*
     * No-argument constructor.
     * JPA uses this constructor to create User objects when retrieving records from the database.
     */
    public User() {
    }

    // Getters and setters allow other layers to access and modify fields.

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
