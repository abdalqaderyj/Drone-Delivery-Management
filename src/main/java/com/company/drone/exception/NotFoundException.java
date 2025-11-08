package com.company.drone.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when a requested resource cannot be found in the system.
 * <p>
 * Common scenarios:
 * <ul>
 *   <li>Order ID does not exist</li>
 *   <li>Drone ID does not exist</li>
 *   <li>User ID does not exist</li>
 *   <li>Enduser attempting to access an order they don't own (leak-safe 404)</li>
 * </ul>
 * </p>
 * <p>
 * Maps to HTTP 404 Not Found status code.
 * For security reasons, 404 is also used when a resource exists but the requester
 * lacks ownership/permission, preventing information leakage.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public class NotFoundException extends ApiException {

    /**
     * Constructs a new NotFoundException with a machine-readable code and message.
     *
     * @param code the error code (e.g., "ORDER_NOT_FOUND", "DRONE_NOT_FOUND")
     * @param message human-readable error message
     */
    public NotFoundException(String code, String message) {
        super(HttpStatus.NOT_FOUND, code, message);
    }
}
