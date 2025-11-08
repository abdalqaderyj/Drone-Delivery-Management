package com.company.drone.model.enums;

/**
 * Enumeration representing the types of users in the drone delivery system.
 * <p>
 * The system supports three distinct user types, each with specific roles and permissions:
 * <ul>
 *   <li>ADMIN - System administrators with full access to manage drones and orders</li>
 *   <li>ENDUSER - Customers who can submit and manage their own delivery orders</li>
 *   <li>DRONE - Autonomous agents that execute delivery operations</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public enum UserType {
    /**
     * Administrator user with full system access and management capabilities.
     */
    ADMIN,

    /**
     * End user (customer) who can create and manage their own orders.
     */
    ENDUSER,

    /**
     * Drone agent that performs delivery operations and status updates.
     */
    DRONE
}
