package com.company.drone.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for successful authentication.
 * <p>
 * Contains the JWT token that clients must include in subsequent requests
 * via the Authorization header.
 * </p>
 * <p>
 * Example:
 * <pre>
 * {
 *   "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
 * }
 * </pre>
 * </p>
 * <p>
 * Usage:
 * Clients should send the token in the Authorization header as:
 * {@code Authorization: Bearer <token>}
 * </p>
 * <p>
 * Note: Per TRD specification, the token is returned WITHOUT the "Bearer " prefix.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    /**
     * JWT token for authentication.
     * Clients must include this token in the Authorization header
     * for all subsequent requests: {@code Authorization: Bearer <token>}
     */
    private String token;
}
