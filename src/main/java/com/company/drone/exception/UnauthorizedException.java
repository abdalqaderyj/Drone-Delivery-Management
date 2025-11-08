package com.company.drone.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when authentication fails or is missing.
 * <p>
 * Common scenarios:
 * <ul>
 *   <li>Missing Authorization header</li>
 *   <li>Invalid or expired JWT token</li>
 *   <li>JWT signature verification failure</li>
 *   <li>User/drone not found during authentication</li>
 * </ul>
 * </p>
 * <p>
 * Maps to HTTP 401 Unauthorized status code.
 * Indicates the request requires valid authentication credentials.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public class UnauthorizedException extends ApiException {

    /**
     * Constructs a new UnauthorizedException with a machine-readable code and message.
     *
     * @param code the error code (e.g., "INVALID_TOKEN", "TOKEN_EXPIRED")
     * @param message human-readable error message
     */
    public UnauthorizedException(String code, String message) {
        super(HttpStatus.UNAUTHORIZED, code, message);
    }
}
