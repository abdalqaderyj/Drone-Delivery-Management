package com.company.drone.model.entity;

import com.company.drone.model.embedded.HistoryEntry;
import com.company.drone.model.embedded.LatLon;
import com.company.drone.model.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * MongoDB document entity representing a delivery order in the system.
 * <p>
 * Orders are created by endusers and progress through multiple states from
 * creation to final delivery (or failure/cancellation). The order lifecycle
 * is tracked via status transitions recorded in the history field.
 * </p>
 * <p>
 * State Machine:
 * <ul>
 *   <li>PENDING → ASSIGNED (drone reserves)</li>
 *   <li>ASSIGNED → IN_TRANSIT (drone picks up)</li>
 *   <li>IN_TRANSIT → DELIVERED (successful delivery)</li>
 *   <li>IN_TRANSIT → FAILED (delivery failure, terminal)</li>
 *   <li>ASSIGNED|IN_TRANSIT → PENDING (drone breaks, order released with handoff location)</li>
 *   <li>PENDING|ASSIGNED → CANCELLED (enduser cancels before pickup)</li>
 * </ul>
 * </p>
 * <p>
 * Handoff Semantics:
 * When a drone breaks while carrying an order, the order is returned to PENDING status
 * with handoffLocation set to the drone's last known position. The next drone must
 * pick up from handoffLocation instead of origin.
 * </p>
 * <p>
 * Indexes:
 * <ul>
 *   <li>Compound index on {status, createdAt} for FIFO reservation</li>
 *   <li>Index on assignedDroneId for drone-to-order lookups</li>
 *   <li>Compound index on {createdByUserId, createdAt} for user order history</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Document(collection = "orders")
@CompoundIndexes({
    @CompoundIndex(name = "status_created_idx", def = "{'status': 1, 'createdAt': 1}"),
    @CompoundIndex(name = "user_created_idx", def = "{'createdByUserId': 1, 'createdAt': -1}")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    /**
     * Unique identifier for the order.
     * MongoDB ObjectId represented as a string.
     */
    @Id
    private String id;

    /**
     * Reference to the user who created this order.
     * Used for ownership validation and access control.
     */
    @Indexed
    private String createdByUserId;

    /**
     * Current status of the order in its lifecycle.
     * Determines valid operations and transitions.
     */
    private OrderStatus status;

    /**
     * Origin location where the order should be picked up.
     * Used for initial pickup unless handoffLocation is set.
     */
    private LatLon origin;

    /**
     * Destination location where the order should be delivered.
     * Target for ETA calculation and navigation.
     */
    private LatLon destination;

    /**
     * Optional handoff location set when a drone breaks while carrying this order.
     * <p>
     * When present, the next drone must pick up from this location instead of origin.
     * Represents the last known position of the broken drone.
     * </p>
     * Null for orders that have never been handed off due to drone breakage.
     */
    private LatLon handoffLocation;

    /**
     * Reference to the drone currently assigned to this order.
     * <ul>
     *   <li>Null when status is PENDING, DELIVERED, FAILED, or CANCELLED</li>
     *   <li>Non-null when status is ASSIGNED or IN_TRANSIT</li>
     * </ul>
     */
    @Indexed
    private String assignedDroneId;

    /**
     * Last known location of the order (mirrors assigned drone's location).
     * <p>
     * Updated during:
     * <ul>
     *   <li>Pickup (set to pickup location)</li>
     *   <li>Heartbeats while IN_TRANSIT (tracks delivery progress)</li>
     *   <li>Delivery or failure (final location)</li>
     * </ul>
     * </p>
     * Null for PENDING orders or before pickup.
     */
    private LatLon lastKnownLocation;

    /**
     * Estimated time of arrival at destination.
     * <p>
     * Calculated using simple heuristic: straight-line distance divided by average speed.
     * Recomputed on pickup and each heartbeat while IN_TRANSIT.
     * </p>
     * Null for PENDING or ASSIGNED orders.
     */
    private Instant eta;

    /**
     * Timestamp when this order was created.
     * Represented in UTC.
     * Used for FIFO reservation ordering.
     */
    private Instant createdAt;

    /**
     * Timestamp when this order was last updated.
     * Represented in UTC.
     * Updated on every state transition and field modification.
     */
    private Instant updatedAt;

    /**
     * Audit trail of all status transitions and significant events.
     * <p>
     * Each entry records:
     * <ul>
     *   <li>Status at that point in time</li>
     *   <li>Timestamp of the transition</li>
     *   <li>Optional location (for pickup, delivery, failure)</li>
     *   <li>Optional details (for error context or system notes)</li>
     * </ul>
     * </p>
     * Provides complete lifecycle tracking for debugging and customer support.
     */
    @Builder.Default
    private List<HistoryEntry> history = new ArrayList<>();

    /**
     * Adds a history entry to the order's audit trail.
     *
     * @param entry the history entry to add
     */
    public void addHistory(HistoryEntry entry) {
        if (this.history == null) {
            this.history = new ArrayList<>();
        }
        this.history.add(entry);
    }
}
