package com.company.drone.dto.response;

import com.company.drone.model.embedded.LatLon;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * DTO representing a summary of an order for API responses.
 * <p>
 * Includes all relevant order information such as status, locations,
 * assigned drone, ETA, and timestamps.
 * </p>
 * <p>
 * Null fields are excluded from JSON serialization to reduce response size.
 * </p>
 * <p>
 * Example:
 * <pre>
 * {
 *   "id": "507f1f77bcf86cd799439011",
 *   "status": "IN_TRANSIT",
 *   "origin": { "lat": 24.7136, "lon": 46.6753 },
 *   "destination": { "lat": 24.7743, "lon": 46.7386 },
 *   "assignedDroneId": "507f191e810c19729de860ea",
 *   "lastKnownLocation": { "lat": 24.7440, "lon": 46.7070 },
 *   "eta": "2025-11-07T19:45:00Z",
 *   "createdAt": "2025-11-07T19:30:00Z",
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
public class OrderSummary {

    /**
     * Unique identifier of the order.
     */
    private String id;

    /**
     * Current status of the order.
     * Possible values: PENDING, ASSIGNED, IN_TRANSIT, DELIVERED, FAILED, CANCELLED
     */
    private String status;

    /**
     * Origin location where the order should be picked up.
     * For initial orders, this is the customer's pickup location.
     * May be updated to handoffLocation if a drone breaks during delivery.
     */
    private LatLon origin;

    /**
     * Final destination where the order should be delivered.
     */
    private LatLon destination;

    /**
     * Handoff location set when a drone breaks while carrying this order.
     * The next drone must pick up from this location instead of the original origin.
     * Only present when the order has been released from a broken drone.
     */
    private LatLon handoffLocation;

    /**
     * ID of the drone currently assigned to this order.
     * Null when status is PENDING, DELIVERED, FAILED, or CANCELLED.
     */
    private String assignedDroneId;

    /**
     * Last known location of the order during transit.
     * Updated via drone heartbeat calls while the order is IN_TRANSIT.
     */
    private LatLon lastKnownLocation;

    /**
     * Estimated time of arrival at the destination.
     * Calculated based on current location, destination, and average speed.
     * Recalculated on each heartbeat update.
     */
    private Instant eta;

    /**
     * Timestamp when the order was created.
     */
    private Instant createdAt;

    /**
     * Timestamp when the order was last updated.
     */
    private Instant updatedAt;
}
