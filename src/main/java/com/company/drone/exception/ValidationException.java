package com.company.drone.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Exception thrown when semantic validation fails for a request.
 * <p>
 * Used for business-level validation errors beyond basic syntax/format validation.
 * Common scenarios:
 * <ul>
 *   <li>Pickup location too far from origin/handoffLocation (PICKUP_TOO_FAR)</li>
 *   <li>Origin and destination are identical (ORIGIN_EQUALS_DEST)</li>
 *   <li>Invalid coordinate ranges or business constraints</li>
 * </ul>
 * </p>
 * <p>
 * Maps to HTTP 422 Unprocessable Entity status code.
 * Distinguished from 400 Bad Request (syntax errors) by representing semantically
 * invalid but syntactically correct requests.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public class ValidationException extends ApiException {

    /**
     * Constructs a new ValidationException with a machine-readable code and message.
     *
     * @param code the error code (e.g., "PICKUP_TOO_FAR", "ORIGIN_EQUALS_DEST")
     * @param message human-readable error message
     */
    public ValidationException(String code, String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, code, message);
    }

    /**
     * Constructs a new ValidationException with code, message, and additional details.
     *
     * @param code the error code
     * @param message human-readable error message
     * @param details additional validation context (e.g., distances, field values)
     */
    public ValidationException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, code, message, details);
    }
}
