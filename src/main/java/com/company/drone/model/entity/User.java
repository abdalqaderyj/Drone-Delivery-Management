package com.company.drone.model.entity;

import com.company.drone.model.enums.UserType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * MongoDB document entity representing a user in the drone delivery system.
 * <p>
 * This entity serves as the unified principal for all actors in the system:
 * administrators, end users (customers), and drones. Each user is uniquely
 * identified by the combination of name and type.
 * </p>
 * <p>
 * Authentication Flow:
 * <ul>
 *   <li>For this assessment, authentication is passwordless (per client spec)</li>
 *   <li>JWT tokens are issued based solely on name and type</li>
 *   <li>passwordHash field is reserved but unused</li>
 * </ul>
 * </p>
 * <p>
 * Indexes:
 * <ul>
 *   <li>Compound unique index on {name, type} ensures name uniqueness within each user type</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Document(collection = "users")
@CompoundIndex(name = "name_type_idx", def = "{'name': 1, 'type': 1}", unique = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    /**
     * Unique identifier for the user.
     * MongoDB ObjectId represented as a string.
     */
    @Id
    private String id;

    /**
     * Display name of the user or drone.
     * Must be unique within the user type (enforced by compound index).
     * <p>
     * Examples:
     * <ul>
     *   <li>"admin-001" (type=ADMIN)</li>
     *   <li>"john.doe" (type=ENDUSER)</li>
     *   <li>"drone-alpha-1" (type=DRONE)</li>
     * </ul>
     * </p>
     */
    private String name;

    /**
     * The type/role of this user.
     * Determines authorization level and available operations.
     */
    private UserType type;

    /**
     * BCrypt hashed password.
     * <p>
     * Reserved for future use; not utilized in the current passwordless authentication flow.
     * Per client assessment requirements, authentication is based on name and type only,
     * assuming an upstream allowlist mechanism.
     * </p>
     */
    private String passwordHash;

    /**
     * Timestamp when this user was created.
     * Represented in UTC.
     */
    private Instant createdAt;
}
