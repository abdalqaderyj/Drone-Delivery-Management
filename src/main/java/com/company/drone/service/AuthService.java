package com.company.drone.service;

import com.company.drone.model.enums.UserType;

/**
 * Service interface for authentication operations.
 * <p>
 * Handles user authentication and JWT token issuance for the drone delivery system.
 * Per TRD specification, authentication is passwordless based on name and type only,
 * assuming upstream allowlist protection.
 * </p>
 * <p>
 * Responsibilities:
 * <ul>
 *   <li>Validate user existence by name and type</li>
 *   <li>Generate JWT tokens with appropriate claims (sub, name, role)</li>
 *   <li>Ensure tokens are self-signed with HS256 algorithm</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public interface AuthService {

    /**
     * Issues a JWT token for the given user name and type.
     * <p>
     * Creates or retrieves the user from the database and generates a JWT token
     * containing claims for subject (user ID), name, and role.
     * </p>
     * <p>
     * Token structure:
     * <ul>
     *   <li>sub: user ID</li>
     *   <li>name: user name</li>
     *   <li>role: ADMIN|ENDUSER|DRONE</li>
     *   <li>iat: issued at timestamp</li>
     *   <li>exp: expiration timestamp (configurable, default 60 minutes)</li>
     * </ul>
     * </p>
     * <p>
     * Note: Per TRD, this is passwordless authentication. The system assumes
     * upstream allowlist protection for security.
     * </p>
     *
     * @param name the user/drone name
     * @param type the user type (ADMIN, ENDUSER, or DRONE)
     * @return JWT token string (without "Bearer " prefix)
     * @throws IllegalArgumentException if name is null/empty or type is null
     */
    String issueToken(String name, UserType type);
}
