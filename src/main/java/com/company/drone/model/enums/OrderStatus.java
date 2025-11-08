package com.company.drone.model.enums;

/**
 * Enumeration representing the lifecycle status of a delivery order.
 * <p>
 * Orders progress through various states from creation to completion:
 * <ul>
 *   <li>PENDING - Order created and waiting for drone assignment</li>
 *   <li>ASSIGNED - Order assigned to a drone but not yet picked up</li>
 *   <li>IN_TRANSIT - Order picked up and being delivered</li>
 *   <li>DELIVERED - Order successfully delivered to destination</li>
 *   <li>FAILED - Delivery failed and marked as terminal state</li>
 *   <li>CANCELLED - Order cancelled by enduser before pickup</li>
 * </ul>
 * </p>
 * <p>
 * Valid state transitions:
 * <ul>
 *   <li>PENDING → ASSIGNED (drone reserves the order)</li>
 *   <li>ASSIGNED → IN_TRANSIT (drone picks up the order)</li>
 *   <li>IN_TRANSIT → DELIVERED (successful delivery)</li>
 *   <li>IN_TRANSIT → FAILED (delivery failure, terminal)</li>
 *   <li>ASSIGNED|IN_TRANSIT → PENDING (drone breaks, order released for reassignment with handoff location)</li>
 *   <li>PENDING|ASSIGNED → CANCELLED (enduser cancels before pickup)</li>
 * </ul>
 * </p>
 * <p>
 * Terminal states (no further transitions): DELIVERED, FAILED, CANCELLED
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public enum OrderStatus {
    /**
     * Order is created and waiting for a drone to reserve it.
     * Available for assignment via FIFO reservation policy.
     */
    PENDING,

    /**
     * Order has been assigned to a drone but not yet picked up.
     * Can be cancelled by enduser or released if drone breaks.
     */
    ASSIGNED,

    /**
     * Order has been picked up and is in transit to destination.
     * Cannot be cancelled; can only transition to DELIVERED, FAILED, or PENDING (if drone breaks).
     */
    IN_TRANSIT,

    /**
     * Order successfully delivered to destination.
     * Terminal state.
     */
    DELIVERED,

    /**
     * Delivery failed due to operational issues.
     * Terminal state; does not re-enter the pool for reassignment.
     */
    FAILED,

    /**
     * Order cancelled by enduser before pickup.
     * Terminal state; only possible when order is PENDING or ASSIGNED.
     */
    CANCELLED
}
