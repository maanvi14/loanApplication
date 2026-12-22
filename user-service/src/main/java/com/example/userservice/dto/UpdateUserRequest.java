package com.example.userservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/* Update User Request DTO: It's purpose is to carry the updated details from the client when the PUT /users/{id} API is called.
 * We are implementing Redis caching in the user service.
 * When a user's details are updated in MySQL, the corresponding cached entry in Redis must also be refreshed or evicted.
 * This dto defines the data required for that update operation.
 * I have created separate DTO as it keeps API request data separate from the user entity, preventing clients from directly controlling database fields such as the userID and account creation timestamp.
 */
public class UpdateUserRequest {
    //Name must not be null, empty or contain ony whitespace.
    @NotBlank(message = "Name is required")
    String name;

    //Ensures that the updated email follows a valid email format
    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email")
    String email;

    // Ensures that the phone number contains exactly 10 digits.
    @NotBlank(message = "Phone number is required")
    @Pattern(
            regexp = "^[0-9]{10}$",
            message = "Phone number must contain exactly 10 digits"
    )
    String phoneNumber;

    // Returns the updated name.
    public String getName() {
        return name;
    }

    // Returns the updated email.
    public String getEmail() {
        return email;
    }

    // Returns the updated phone number.
    public String getPhoneNumber() {
        return phoneNumber;
    }
}
