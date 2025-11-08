package com.company.drone.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * DTO representing a summary of a drone for API responses.
 * <p>
 * Includes drone identification, current status, location, assigned order,
 * and last heartbeat timestamp.
 * </p>
 * <p>
 * Null fields are excluded from JSON serialization.
 * </p>
 * <p>
 * Example:
 * <pre>
 * {
 *   "id": "507f191e810c19729de860ea",
 *   "name": "drone-001",
 *   "status": "DELIVERING",
 *   "latitude": 24.7440,
 *   "longitude": 46.7070,
 *   "currentOrderId": "507f1f77bcf86cd799439011",
 *   "lastHeartbeatAt": "2025-11-07T19:37:00Z",
 *   "createdAt": "2025-11-01T10:00:00Z",
 *   "updatedAt": "2025-11-07T19:37:00Z"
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
public class DroneSummary {

    /**
     * Unique identifier of the drone.
     */
    private String id;

    /**
     * Unique name of the drone.
     */
    private String name;

    /**
     * Current operational status of the drone.
     * Possible values: IDLE, DELIVERING, BROKEN
     */
    private String status;

    /**
     * Current latitude position of the drone.
     * Updated via heartbeat calls.
     */
    private Double latitude;

    /**
     * Current longitude position of the drone.
     * Updated via heartbeat calls.
     */
    private Double longitude;

    /**
     * ID of the order currently assigned to this drone.
     * Null when the drone is IDLE or BROKEN without an active order.
     */
    private String currentOrderId;

    /**
     * Timestamp of the last heartbeat received from this drone.
     * Used to monitor drone connectivity and health.
     */
    private Instant lastHeartbeatAt;

    /**
     * Timestamp when the drone was registered in the system.
     */
    private Instant createdAt;

    /**
     * Timestamp when the drone information was last updated.
     */
    private Instant updatedAt;
}
