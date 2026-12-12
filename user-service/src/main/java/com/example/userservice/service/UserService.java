package com.example.userservice.service;

import com.example.userservice.entity.User;
import com.example.userservice.repository.UserRepository;

import org.springframework.stereotype.Service;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.List;

/*
SERVICE LAYER: UserService contains the business logic related to users.
It receives requests from the Controller layer and uses UserRepository to perform database operations.
 */
@Service //@Service: tells Spring to create and manage this class as a bean.
public class UserService {

    private final UserRepository userRepository;

    //Constructor Injection: Spring automatically provides the UserRepository object when creating the UserService bean.
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Creates a new user and saves it in the database.
    public User createUser(User user) {

        // Records the date and time when the user is created.
        user.setCreatedAt(LocalDateTime.now());

        return userRepository.save(user);
    }

    /*
     * Retrieves a user using their ID.
     *
     * findById() returns an Optional because the user might not exist in the database.
     */
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found with ID: " + id));
    }

    // Retrieves all users from the database.
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
}
