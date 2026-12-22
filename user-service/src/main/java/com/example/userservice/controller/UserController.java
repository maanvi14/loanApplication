package com.example.userservice.controller;

import com.example.userservice.entity.User;
import com.example.userservice.service.UserService;
import com.example.userservice.dto.CreateUserRequest;
import com.example.userservice.dto.UserResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import jakarta.validation.Valid;
import com.example.userservice.dto.UpdateUserRequest;
/*
 * CONTROLLER LAYER: UserController handles incoming HTTP requests related to users.
 *
 * It receives user details from the client, calls UserService to process
 * the request, and returns the appropriate HTTP response.
 *
 * It acts as the entry point to the User Service microservice.
 */

@RestController
// Marks this class as a REST controller.
// Returned Java objects are automatically converted into JSON.

@RequestMapping("/users")
// Defines the common URL path for all user-related endpoints.

public class UserController {

    // Dependency on the service layer.
    // The controller delegates business operations to UserService.
    private final UserService userService;

    /*
     * CONSTRUCTOR INJECTION:
     * Spring automatically provides the UserService bean.
     * final ensures that the dependency cannot be reassigned.
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }


    // =========================================================================
    // API 1: POST /users - CREATE A NEW USER
    // =========================================================================

    /*
     * @PostMapping maps HTTP POST requests to this method.
     *
     * @RequestBody converts incoming JSON into CreateUserRequest.
     *
     * @Valid triggers validation of the request fields.
     *
     * ResponseEntity allows us to return both the response body
     * and the HTTP status code.
     */

    @PostMapping
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request) {

        // STEP 1: Convert the incoming request DTO into a User entity.
        User user = new User();

        user.setName(request.name());
        user.setEmail(request.email());
        user.setPhoneNumber(request.phoneNumber());

        // STEP 2: Call the service layer to create and save the user.
        User savedUser = userService.createUser(user);

        // STEP 3: Convert the saved entity into a response DTO.
        UserResponse response = toResponse(savedUser);

        // STEP 4: Return HTTP 201 CREATED with the response DTO.
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // =========================================================================
    // API 2: GET /users/{id} - FETCH A USER BY ID
    // =========================================================================

    /*
     * @GetMapping("/{id}") maps GET requests containing a user ID.
     *
     * @PathVariable extracts the ID from the URL.
     *
     * The service fetches the user from the database.
     * We convert the returned entity into UserResponse before sending it.
     */

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id) {

        // STEP 1: Fetch the user using the service layer.
        User user = userService.getUserById(id);

        // STEP 2: Convert the entity into a response DTO.
        UserResponse response = toResponse(user);

        // STEP 3: Return HTTP 200 OK with the response DTO.
        return ResponseEntity.ok(response);
    }


    // =========================================================================
    // API 3: GET /users - FETCH ALL USERS
    // =========================================================================

    /*
     * @GetMapping maps GET /users to this method.
     *
     * The service retrieves all users from the database.
     * Each User entity is converted into a UserResponse DTO.
     */

    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {

        // STEP 1: Fetch all users through the service layer.
        List<User> users = userService.getAllUsers();

        // STEP 2: Convert every User entity into a UserResponse DTO.
        List<UserResponse> responses = users.stream()
                .map(this::toResponse)
                .toList();

        // STEP 3: Return HTTP 200 OK with the list of response DTOs.
        return ResponseEntity.ok(responses);
    }
    /*
     * MONTH 3 IMPLEMENTATION – REDIS CACHE MANAGEMENT
     *
     * As part of Month 3, we are extending the User Service to support updating and deleting existing users.
     *
     * These operations are integrated with Redis cache management:
     *
     * 1. PUT /users/{id}:
     *    Updates user details in MySQL and evicts the corresponding cached entry from Redis to prevent stale data.
     *
     * 2. DELETE /users/{id}:
     *    Deletes the user from MySQL and evicts the corresponding cached entry from Redis to prevent deleted user data
     *    from remaining in the cache.
     *
     * This ensures that Redis stays consistent with the latest user data stored in MySQL.
     */
     // =========================================================================
    //  API 4: PUT /users/{id} - UPDATE USER DETAILS
   // =========================================================================

    /*
     * @PutMapping maps HTTP PUT requests to this method.
     *
     * @PathVariable extracts the user ID from the URL.
     *
     * @RequestBody converts the incoming JSON into UpdateUserRequest.
     *
     * @Valid triggers validation of the updated user details.
     *
     * The service updates the user in MySQL and @CacheEvict removes the corresponding user entry from Redis.
     */

    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request) {

        // STEP 1: Update the user through the service layer.
        User updatedUser = userService.updateUser(id, request);

        // STEP 2: Convert the updated entity into a response DTO.
        UserResponse response = toResponse(updatedUser);

        // STEP 3: Return HTTP 200 OK with the updated user details.
        return ResponseEntity.ok(response);
    }


// =========================================================================
// API 5: DELETE /users/{id} - DELETE A USER
// =========================================================================

    /*
     * @DeleteMapping maps HTTP DELETE requests to this method.
     *
     * @PathVariable extracts the user ID from the URL.
     *
     * The service deletes the user from MySQL and @CacheEvict removes the corresponding entry from Redis.
     */

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {

        // STEP 1: Delete the user through the service layer.
        userService.deleteUser(id);

        // STEP 2: Return HTTP 204 NO CONTENT after successful deletion.
        return ResponseEntity.noContent().build();
    }


    // =========================================================================
    // HELPER METHOD: CONVERT USER ENTITY INTO USER RESPONSE DTO
    // =========================================================================

    /*
     * WHY THIS METHOD?
     *
     * The User entity represents the database structure.
     * UserResponse represents the data we want to expose through our API.
     *
     * This conversion prevents the API from directly exposing the entity.
     *
     * Reusing this method avoids writing the same conversion logic
     * separately in all three endpoints.
     */

    private UserResponse toResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getCreatedAt()
        );
    }
}

