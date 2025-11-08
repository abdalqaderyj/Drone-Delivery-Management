package com.company.drone.model.entity;

import com.company.drone.model.enums.DroneStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * MongoDB document entity representing a drone in the delivery system.
 * <p>
 * Tracks the operational state of each drone including its current status,
 * location, assigned order, and last communication timestamp.
 * </p>
 * <p>
 * Business Rules:
 * <ul>
 *   <li>A drone can hold at most one job (currentOrderId) at a time</li>
 *   <li>When IDLE, the drone is available to reserve new orders</li>
 *   <li>When DELIVERING, the drone has an assigned order and is in transit</li>
 *   <li>When BROKEN, any assigned order is released for reassignment</li>
 * </ul>
 * </p>
 * <p>
 * Indexes:
 * <ul>
 *   <li>Unique index on 'name' for drone identification</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Document(collection = "drones")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Drone {

    /**
     * Unique identifier for the drone.
     * MongoDB ObjectId represented as a string.
     */
    @Id
    private String id;

    /**
     * Unique name/identifier for the drone.
     * Used for authentication and display purposes.
     * <p>
     * Examples: "drone-001", "alpha-hawk-5", "delivery-bot-42"
     * </p>
     */
    @Indexed(unique = true)
    private String name;

    /**
     * Current operational status of the drone.
     * Determines eligibility for job assignment and operational state.
     */
    private DroneStatus status;

    /**
     * Current latitude coordinate of the drone.
     * Updated via heartbeat mechanism; may be null if location not yet reported.
     * Valid range: -90 to +90 degrees.
     */
    private Double latitude;

    /**
     * Current longitude coordinate of the drone.
     * Updated via heartbeat mechanism; may be null if location not yet reported.
     * Valid range: -180 to +180 degrees.
     */
    private Double longitude;

    /**
     * Reference to the currently assigned order (if any).
     * <ul>
     *   <li>Null when drone is IDLE or BROKEN with no active assignment</li>
     *   <li>Non-null when drone is DELIVERING</li>
     * </ul>
     * <p>
     * Atomically managed during reservation and state transitions to maintain
     * one-job-per-drone invariant.
     * </p>
     */
    private String currentOrderId;

    /**
     * Timestamp of the last heartbeat received from this drone.
     * Used for tracking drone connectivity and detecting stale/disconnected drones.
     * Null if no heartbeat has ever been received.
     */
    private Instant lastHeartbeatAt;

    /**
     * Timestamp when this drone was created in the system.
     * Represented in UTC.
     */
    private Instant createdAt;

    /**
     * Timestamp when this drone record was last updated.
     * Represented in UTC.
     * Updated on status changes, location updates, and order assignments.
     */
    private Instant updatedAt;
}
