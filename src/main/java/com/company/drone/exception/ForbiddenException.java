package com.company.drone.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when an authenticated user lacks authorization for the requested operation.
 * <p>
 * Common scenarios:
 * <ul>
 *   <li>Enduser attempting to access another user's orders</li>
 *   <li>Drone attempting to operate on another drone's ID</li>
 *   <li>Non-admin attempting to access admin-only endpoints</li>
 *   <li>Role-based access control violations</li>
 * </ul>
 * </p>
 * <p>
 * Maps to HTTP 403 Forbidden status code.
 * Indicates the authenticated user does not have permission for the requested resource/operation.
 * Distinguished from 401 (authentication missing/invalid) and 404 (resource not found or leak-safe denial).
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public class ForbiddenException extends ApiException {

    /**
     * Constructs a new ForbiddenException with a machine-readable code and message.
     *
     * @param code the error code (e.g., "ACCESS_DENIED", "INSUFFICIENT_PERMISSIONS")
     * @param message human-readable error message
     */
    public ForbiddenException(String code, String message) {
        super(HttpStatus.FORBIDDEN, code, message);
    }
}
