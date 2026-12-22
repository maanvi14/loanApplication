package com.example.userservice.repository;

import com.example.userservice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmail(String email);

    // Checks whether another user already has this email, excluding the user being updated.
    /* Spring Data JPA automatically generates the database query from this method name, so no SQL query is required.
     * existsByEmailAndIdNot() is a Spring Data JPA derived query method.
     * - existsBy: Checks whether a matching record exists.
     * - Email: Matches the email column.
     * - And: Combines two conditions.
     * - IdNot: Excludes the user whose ID is provided.
     *
     * Checks whether the email provided during a profile update is already registered with any other user.
     *
     * The current user's ID is excluded because a user is allowed to retain their existing email while updating other details.
     *
     * Example:
     * If User ID 8 updates their name but keeps maanvi@gmail.com,
     * the update should be allowed because this email belongs to them.
     * However, if they try using priya@gmail.com, which belongs to
     * User ID 2, the update should be rejected.
     *
     * This ensures email uniqueness without incorrectly rejecting a valid profile update.
     */
    boolean existsByEmailAndIdNot(String email, Long id);
}
