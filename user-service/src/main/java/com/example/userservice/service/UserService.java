package com.example.userservice.service;

import com.example.userservice.entity.User;
import com.example.userservice.repository.UserRepository;
import com.example.userservice.exception.DuplicateEmailException;
import com.example.userservice.exception.UserNotFoundException;

import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import com.example.userservice.dto.UpdateUserRequest;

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

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new DuplicateEmailException();
        }

        // Records the date and time when the user is created.
        user.setCreatedAt(LocalDateTime.now());

        return userRepository.save(user);
    }

    /*
     * Retrieves a user using their ID.
     *
     * findById() returns an Optional because the user might not exist in the database.
     */
    /*
     * Retrieves a user using their ID.
     *
     * @Cacheable:
     * - Checks Redis for a cached user using the ID as the key.
     * - If found, returns the cached user without querying MySQL.
     * - If not found, executes this method and stores the result in Redis.
     */
    @Cacheable(value = "users", key = "#id")
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() ->
                        new UserNotFoundException(id));
    }

    /*
     * Updates an existing user's details in MySQL.
     *
     * Checks whether the user exists and whether the new email is already registered with another user.
     *
     * After a successful update, @CacheEvict removes the old cached entry from Redis. The next GET request fetches the updated details from MySQL and caches them again.
     */
    @CacheEvict(value = "users", key = "#id")
    public User updateUser(Long id, UpdateUserRequest request) {

        // Finds the existing user or throws an exception if the ID does not exist.
        User existingUser = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        // Prevents the user from using an email already registered by another user.
        if (userRepository.existsByEmailAndIdNot(request.getEmail(), id)) {
            throw new DuplicateEmailException();
        }

        // Updates the user's existing details.
        existingUser.setName(request.getName());
        existingUser.setEmail(request.getEmail());
        existingUser.setPhoneNumber(request.getPhoneNumber());

        // Saves the updated user in MySQL.
        return userRepository.save(existingUser);
    }

    /*
     * Deletes an existing user from MySQL.
     *
     * @CacheEvict removes the corresponding user entry from Redis after the database deletion succeeds, preventing deleted user details from remaining in the cache.
     */
    @CacheEvict(value = "users", key = "#id")
    public void deleteUser(Long id) {

        // Checks whether the user exists before attempting deletion.
        User existingUser = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        // Deletes the user from MySQL.
        userRepository.delete(existingUser);
    }

    // Retrieves all users from the database.
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
}
