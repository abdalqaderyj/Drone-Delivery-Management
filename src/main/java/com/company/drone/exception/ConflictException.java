package com.company.drone.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Exception thrown when a requested operation conflicts with the current state of the system.
 * <p>
 * Common scenarios:
 * <ul>
 *   <li>Attempting to reserve an order when drone is not IDLE</li>
 *   <li>Invalid state transitions (e.g., pickup without assigned order)</li>
 *   <li>Concurrent modification conflicts</li>
 *   <li>Business rule violations (e.g., drone already has currentOrderId)</li>
 * </ul>
 * </p>
 * <p>
 * Maps to HTTP 409 Conflict status code.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public class ConflictException extends ApiException {

    /**
     * Constructs a new ConflictException with a machine-readable code and message.
     *
     * @param code the error code (e.g., "INVALID_STATE_TRANSITION")
     * @param message human-readable error message
     */
    public ConflictException(String code, String message) {
        super(HttpStatus.CONFLICT, code, message);
    }

    /**
     * Constructs a new ConflictException with code, message, and additional details.
     *
     * @param code the error code
     * @param message human-readable error message
     * @param details additional context about the conflict
     */
    public ConflictException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.CONFLICT, code, message, details);
    }
}
