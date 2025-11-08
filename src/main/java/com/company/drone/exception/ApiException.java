package com.company.drone.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Base exception class for all API-related errors in the drone delivery system.
 * <p>
 * Provides a structured approach to error handling with:
 * <ul>
 *   <li>HTTP status code for the response</li>
 *   <li>Machine-readable error code</li>
 *   <li>Human-readable error message</li>
 *   <li>Optional details map for additional context</li>
 * </ul>
 * </p>
 * <p>
 * Subclasses should define specific error scenarios (e.g., ConflictException,
 * NotFoundException) while maintaining consistency in error representation.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Getter
public class ApiException extends RuntimeException {

    /**
     * HTTP status code to be returned in the response.
     */
    private final HttpStatus status;

    /**
     * Machine-readable error code for client-side error handling.
     * Examples: "ORDER_NOT_FOUND", "INVALID_STATE_TRANSITION", "PICKUP_TOO_FAR"
     */
    private final String code;

    /**
     * Optional additional details providing context about the error.
     * May include field-level validation errors, constraint violations, etc.
     */
    private final Map<String, Object> details;

    /**
     * Constructs a new ApiException with status, code, and message.
     *
     * @param status HTTP status code
     * @param code machine-readable error code
     * @param message human-readable error message
     */
    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = null;
    }

    /**
     * Constructs a new ApiException with status, code, message, and additional details.
     *
     * @param status HTTP status code
     * @param code machine-readable error code
     * @param message human-readable error message
     * @param details optional additional context
     */
    public ApiException(HttpStatus status, String code, String message, Map<String, Object> details) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details;
    }

    /**
     * Constructs a new ApiException with status, code, message, and cause.
     *
     * @param status HTTP status code
     * @param code machine-readable error code
     * @param message human-readable error message
     * @param cause the underlying cause
     */
    public ApiException(HttpStatus status, String code, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
        this.details = null;
    }
}
