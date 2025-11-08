package com.company.drone.model.enums;

/**
 * Enumeration representing the operational status of a drone in the delivery system.
 * <p>
 * A drone's status determines its availability and current operational state:
 * <ul>
 *   <li>IDLE - Drone is available and ready to accept new delivery jobs</li>
 *   <li>DELIVERING - Drone is actively executing a delivery operation</li>
 *   <li>BROKEN - Drone is malfunctioning and requires maintenance; any assigned order is released for reassignment</li>
 * </ul>
 * </p>
 * <p>
 * State transitions are governed by business rules:
 * <ul>
 *   <li>IDLE → DELIVERING (when reserving a job)</li>
 *   <li>DELIVERING → IDLE (when completing or failing a delivery)</li>
 *   <li>Any state → BROKEN (when malfunction detected)</li>
 *   <li>BROKEN → IDLE (when admin marks as fixed)</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public enum DroneStatus {
    /**
     * Drone is idle and available to reserve new delivery jobs.
     * No current order assigned.
     */
    IDLE,

    /**
     * Drone is actively delivering an order.
     * Has a current order assigned and is in transit.
     */
    DELIVERING,

    /**
     * Drone is broken and requires maintenance.
     * Any assigned order is automatically released for reassignment to another drone.
     */
    BROKEN
}
