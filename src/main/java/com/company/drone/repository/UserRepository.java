package com.company.drone.repository;

import com.company.drone.model.entity.User;
import com.company.drone.model.enums.UserType;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * MongoDB repository interface for User entity operations.
 * <p>
 * Provides CRUD operations and custom query methods for user management
 * and authentication. Leverages the compound unique index on {name, type}
 * for efficient lookups.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Repository
public interface UserRepository extends MongoRepository<User, String> {

    /**
     * Finds a user by their name and type combination.
     * <p>
     * This method leverages the compound unique index for optimal performance.
     * Used primarily during authentication to locate the principal.
     * </p>
     *
     * @param name the user's name
     * @param type the user's type (ADMIN, ENDUSER, or DRONE)
     * @return an Optional containing the user if found, empty otherwise
     */
    Optional<User> findByNameAndType(String name, UserType type);

    /**
     * Checks if a user exists with the given name and type.
     * <p>
     * Useful for validation before creating new users to prevent duplicates
     * within the same user type.
     * </p>
     *
     * @param name the user's name
     * @param type the user's type
     * @return true if a user exists with the given name and type, false otherwise
     */
    boolean existsByNameAndType(String name, UserType type);
}
