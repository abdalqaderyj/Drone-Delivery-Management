package com.company.drone.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Standardized error response envelope for all API errors.
 * <p>
 * Provides a consistent structure for error communication:
 * <ul>
 *   <li>code: machine-readable error identifier for client-side handling</li>
 *   <li>message: human-readable error description</li>
 *   <li>details: optional additional context (field errors, constraints, etc.)</li>
 *   <li>traceId: correlation ID for server-side log lookup</li>
 * </ul>
 * </p>
 * <p>
 * Example:
 * <pre>
 * {
 *   "code": "PICKUP_TOO_FAR",
 *   "message": "Drone location is too far from pickup point",
 *   "details": {
 *     "distance": 150.5,
 *     "maxAllowed": 100.0
 *   },
 *   "traceId": "abc-123-def"
 * }
 * </pre>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    /**
     * Machine-readable error code for client-side error handling and localization.
     * <p>
     * Examples:
     * <ul>
     *   <li>ORDER_NOT_FOUND</li>
     *   <li>INVALID_STATE_TRANSITION</li>
     *   <li>PICKUP_TOO_FAR</li>
     *   <li>ACCESS_DENIED</li>
     * </ul>
     * </p>
     */
    private String code;

    /**
     * Human-readable error message providing brief explanation.
     * Suitable for display to end users or developers.
     */
    private String message;

    /**
     * Optional additional details providing context about the error.
     * <p>
     * May contain:
     * <ul>
     *   <li>Field-level validation errors</li>
     *   <li>Constraint violation details</li>
     *   <li>Distance calculations or threshold values</li>
     *   <li>Current vs. expected state information</li>
     * </ul>
     * </p>
     * Excluded from JSON if null.
     */
    private Map<String, Object> details;

    /**
     * Correlation ID for tracing this error in server logs.
     * <p>
     * Used to locate detailed logs and stack traces for debugging.
     * Should match the trace ID logged server-side for the request.
     * </p>
     * Excluded from JSON if null.
     */
    private String traceId;
}
