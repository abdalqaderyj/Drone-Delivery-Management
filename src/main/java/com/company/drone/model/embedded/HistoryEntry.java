package com.company.drone.model.embedded;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Embedded document representing a single entry in an order's history trail.
 * <p>
 * Each history entry captures a state transition or significant event in the
 * order lifecycle, providing an audit trail for tracking and debugging purposes.
 * </p>
 * <p>
 * Typical uses include:
 * <ul>
 *   <li>Recording status changes (PENDING → ASSIGNED, IN_TRANSIT → DELIVERED, etc.)</li>
 *   <li>Tracking location at key milestones (pickup, delivery, failure)</li>
 *   <li>Capturing additional context for troubleshooting (e.g., "compensate drone reserve failure")</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HistoryEntry {

    /**
     * The status value at this point in the order's lifecycle.
     * Typically corresponds to an OrderStatus enum value.
     */
    private String status;

    /**
     * The timestamp when this history entry was created.
     * Represented in UTC.
     */
    private Instant at;

    /**
     * Optional geographic location associated with this history entry.
     * May be null for state transitions that don't involve location tracking.
     * <p>
     * Examples:
     * <ul>
     *   <li>Pickup location when transitioning to IN_TRANSIT</li>
     *   <li>Delivery location when transitioning to DELIVERED</li>
     *   <li>Failure location when transitioning to FAILED</li>
     * </ul>
     * </p>
     */
    private LatLon location;

    /**
     * Optional details providing additional context about this history entry.
     * May include human-readable descriptions, error messages, or system notes.
     * <p>
     * Examples:
     * <ul>
     *   <li>"Compensate drone reserve failure"</li>
     *   <li>"Drone broken, order released for reassignment"</li>
     *   <li>"Cancelled by enduser"</li>
     * </ul>
     * </p>
     */
    private String details;
}
