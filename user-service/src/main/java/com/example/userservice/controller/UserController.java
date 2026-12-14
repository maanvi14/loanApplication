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

/*
 * CONTROLLER LAYER: UserController handles incoming HTTP requests related to users.
 *
 * It receives user details from the client, calls UserService to process the request, and returns an HTTP response.
 *
 * It acts as the entry point to the User Service microservice.
 */
@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    //Constructor Injection: Spring automatically provides the UserService bean.
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /*
     * POST /users
     *
     * Creates a new user.
     *
     * @RequestBody converts incoming JSON into a User object.
     * ResponseEntity allows us to return an HTTP status code along with the response body.
     */
    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {

        User user = new User();
        user.setName(request.name());
        user.setEmail(request.email());
        user.setPhoneNumber(request.phoneNumber());
        User savedUser = userService.createUser(user);
        UserResponse response = new UserResponse(savedUser.getId(), savedUser.getName(),
                savedUser.getEmail(), savedUser.getPhoneNumber(), savedUser.getCreatedAt());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    /*
     * GET /users/{id}
     *
     * Retrieves a user using their ID.
     *
     * @PathVariable extracts the ID from the URL.
     */
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {

        User user = userService.getUserById(id);

        return ResponseEntity.ok(user);
    }
    /*
     * GET /users
     *
     * Retrieves all users from the database.
     *
     * The request is passed to UserService, which fetches
     * all user records through UserRepository.
     */
    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {

        List<User> users = userService.getAllUsers();

        return ResponseEntity.ok(users);
    }

}

