package com.company.drone.exception;

import com.company.drone.dto.response.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Global exception handler for converting exceptions to standardized ErrorResponse format.
 * <p>
 * Handles:
 * <ul>
 *   <li>ApiException and all subclasses (ConflictException, NotFoundException, etc.)</li>
 *   <li>Validation errors (MethodArgumentNotValidException)</li>
 *   <li>Generic exceptions (fallback with 500 status)</li>
 * </ul>
 * </p>
 * <p>
 * Responsibilities:
 * <ul>
 *   <li>Generate unique trace IDs for correlation with server logs</li>
 *   <li>Log exceptions with trace ID for debugging</li>
 *   <li>Convert exceptions to consistent ErrorResponse format</li>
 *   <li>Prevent sensitive information leakage in error messages</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles all ApiException subclasses (ConflictException, NotFoundException, etc.).
     * <p>
     * Extracts status code, error code, message, and optional details from the exception.
     * Generates a unique trace ID for log correlation.
     * </p>
     *
     * @param ex the ApiException
     * @return ResponseEntity with ErrorResponse and appropriate HTTP status
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException ex) {
        String traceId = generateTraceId();
        
        log.error("[TraceId: {}] ApiException - Code: {}, Message: {}", 
                  traceId, ex.getCode(), ex.getMessage(), ex);
        
        ErrorResponse response = ErrorResponse.builder()
                .code(ex.getCode())
                .message(ex.getMessage())
                .details(ex.getDetails())
                .traceId(traceId)
                .build();
        
        return ResponseEntity.status(ex.getStatus()).body(response);
    }

    /**
     * Handles validation errors from @Valid annotations on request bodies.
     * <p>
     * Collects field-level validation errors and returns them in the details map.
     * Maps to HTTP 400 Bad Request.
     * </p>
     *
     * @param ex the MethodArgumentNotValidException
     * @return ResponseEntity with ErrorResponse containing field errors
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex) {
        String traceId = generateTraceId();
        
        Map<String, Object> fieldErrors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }
        
        log.warn("[TraceId: {}] Validation error: {}", traceId, fieldErrors);
        
        ErrorResponse response = ErrorResponse.builder()
                .code("VALIDATION_ERROR")
                .message("Request validation failed")
                .details(fieldErrors)
                .traceId(traceId)
                .build();
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handles IllegalArgumentException from business logic validation.
     * <p>
     * Maps to HTTP 400 Bad Request.
     * </p>
     *
     * @param ex the IllegalArgumentException
     * @return ResponseEntity with ErrorResponse
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException ex) {
        String traceId = generateTraceId();
        
        log.warn("[TraceId: {}] IllegalArgumentException: {}", traceId, ex.getMessage());
        
        ErrorResponse response = ErrorResponse.builder()
                .code("INVALID_ARGUMENT")
                .message(ex.getMessage())
                .traceId(traceId)
                .build();
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handles all other unexpected exceptions (fallback handler).
     * <p>
     * Logs the full stack trace and returns a generic error message to prevent
     * sensitive information leakage.
     * Maps to HTTP 500 Internal Server Error.
     * </p>
     *
     * @param ex the unexpected exception
     * @return ResponseEntity with generic ErrorResponse
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        String traceId = generateTraceId();
        
        log.error("[TraceId: {}] Unexpected exception", traceId, ex);
        
        ErrorResponse response = ErrorResponse.builder()
                .code("INTERNAL_ERROR")
                .message("An unexpected error occurred. Please contact support with trace ID.")
                .traceId(traceId)
                .build();
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    /**
     * Generates a unique trace ID for correlating errors with logs.
     *
     * @return a UUID-based trace ID
     */
    private String generateTraceId() {
        return UUID.randomUUID().toString();
    }
}
