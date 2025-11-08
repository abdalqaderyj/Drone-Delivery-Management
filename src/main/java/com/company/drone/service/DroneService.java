package com.company.drone.service;

import com.company.drone.dto.response.HeartbeatResponse;
import com.company.drone.model.embedded.LatLon;
import com.company.drone.model.entity.Drone;
import com.company.drone.model.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * Service interface for drone operations.
 * <p>
 * Handles the complete drone lifecycle including order reservation, pickup, delivery,
 * failure reporting, breakage handling, and location updates via heartbeat.
 * </p>
 * <p>
 * Key responsibilities:
 * <ul>
 *   <li>Atomic order reservation (FIFO policy)</li>
 *   <li>Proximity-validated pickup</li>
 *   <li>Order delivery and failure reporting</li>
 *   <li>Drone breakage with automatic order handoff</li>
 *   <li>Heartbeat location updates with ETA recalculation</li>
 *   <li>Admin operations (list drones, mark broken/fixed)</li>
 * </ul>
 * </p>
 * <p>
 * Business rules enforced:
 * <ul>
 *   <li>A drone can hold at most one order at a time</li>
 *   <li>Broken drones release their order with handoff location</li>
 *   <li>Fixed drones do not reclaim their previous order</li>
 *   <li>All state transitions are validated and logged in order history</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public interface DroneService {

    /**
     * Reserves the next available order for the given drone.
     * <p>
     * Uses atomic find-and-update with FIFO selection (oldest PENDING order first).
     * Implements two-phase commit pattern with compensation on failure.
     * </p>
     * <p>
     * Preconditions:
     * <ul>
     *   <li>Drone must exist and be in IDLE status</li>
     *   <li>Drone must not have a currentOrderId</li>
     * </ul>
     * </p>
     * <p>
     * Postconditions on success:
     * <ul>
     *   <li>Order status changed from PENDING to ASSIGNED</li>
     *   <li>Order.assignedDroneId set to droneId</li>
     *   <li>Drone status changed to DELIVERING</li>
     *   <li>Drone.currentOrderId set to orderId</li>
     *   <li>History entry added to order</li>
     * </ul>
     * </p>
     * <p>
     * Returns empty Optional if no PENDING orders available.
     * </p>
     *
     * @param droneId the ID of the drone requesting reservation
     * @return the reserved order, or empty if none available
     * @throws com.company.drone.exception.NotFoundException if drone not found
     * @throws com.company.drone.exception.ConflictException if drone not eligible (not IDLE or has currentOrderId)
     */
    Optional<Order> reserve(String droneId);

    /**
     * Marks an order as picked up by the drone.
     * <p>
     * Validates drone proximity to pickup location (origin or handoffLocation if set).
     * Uses configurable radius (default 100m).
     * </p>
     * <p>
     * Preconditions:
     * <ul>
     *   <li>Drone must have an ASSIGNED order</li>
     *   <li>Order status must be ASSIGNED</li>
     *   <li>Drone location must be within pickup radius of pickup location</li>
     * </ul>
     * </p>
     * <p>
     * Postconditions:
     * <ul>
     *   <li>Order status changed to IN_TRANSIT</li>
     *   <li>Order.lastKnownLocation set to drone location</li>
     *   <li>Order.eta calculated based on destination</li>
     *   <li>History entry added with pickup location</li>
     * </ul>
     * </p>
     *
     * @param droneId the drone ID
     * @param droneLocation current drone location
     * @return the updated order
     * @throws com.company.drone.exception.NotFoundException if drone or order not found
     * @throws com.company.drone.exception.ConflictException if drone has no assigned order or wrong status
     * @throws com.company.drone.exception.ValidationException if drone too far from pickup location
     */
    Order pickup(String droneId, LatLon droneLocation);

    /**
     * Marks an order as successfully delivered.
     * <p>
     * Idempotent: calling on an already DELIVERED order returns current state without error.
     * </p>
     * <p>
     * Preconditions:
     * <ul>
     *   <li>Order must be IN_TRANSIT</li>
     *   <li>Drone must be carrying the order</li>
     * </ul>
     * </p>
     * <p>
     * Postconditions:
     * <ul>
     *   <li>Order status changed to DELIVERED</li>
     *   <li>Order.assignedDroneId cleared</li>
     *   <li>Drone status changed to IDLE</li>
     *   <li>Drone.currentOrderId cleared</li>
     *   <li>History entry added</li>
     * </ul>
     * </p>
     *
     * @param droneId the drone ID
     * @return the delivered order
     * @throws com.company.drone.exception.NotFoundException if drone or order not found
     * @throws com.company.drone.exception.ConflictException if order not IN_TRANSIT
     */
    Order delivered(String droneId);

    /**
     * Marks an order as failed (terminal state).
     * <p>
     * Failed orders do not reenter the pool. Idempotent operation.
     * </p>
     * <p>
     * Preconditions:
     * <ul>
     *   <li>Order must be IN_TRANSIT</li>
     *   <li>Drone must be carrying the order</li>
     * </ul>
     * </p>
     * <p>
     * Postconditions:
     * <ul>
     *   <li>Order status changed to FAILED</li>
     *   <li>Order.assignedDroneId cleared</li>
     *   <li>Drone status changed to IDLE</li>
     *   <li>Drone.currentOrderId cleared</li>
     *   <li>History entry added</li>
     * </ul>
     * </p>
     *
     * @param droneId the drone ID
     * @return the failed order
     * @throws com.company.drone.exception.NotFoundException if drone or order not found
     * @throws com.company.drone.exception.ConflictException if order not IN_TRANSIT
     */
    Order failed(String droneId);

    /**
     * Marks a drone as broken and handles order handoff if carrying one.
     * <p>
     * Critical business rule: Once broken, the drone does NOT auto-reclaim its order
     * even if later marked fixed. The order becomes available for any IDLE drone.
     * </p>
     * <p>
     * If drone has an ASSIGNED or IN_TRANSIT order:
     * <ul>
     *   <li>Order status set back to PENDING</li>
     *   <li>Order.handoffLocation set to drone's last known location</li>
     *   <li>Order.assignedDroneId cleared</li>
     *   <li>Next drone must pickup from handoffLocation</li>
     * </ul>
     * </p>
     * <p>
     * Postconditions:
     * <ul>
     *   <li>Drone status changed to BROKEN</li>
     *   <li>Drone.currentOrderId cleared</li>
     *   <li>If had order, order returned to PENDING with handoffLocation</li>
     * </ul>
     * </p>
     * <p>
     * Idempotent: calling on already BROKEN drone returns current state.
     * </p>
     *
     * @param droneId the drone ID
     * @return the updated drone
     * @throws com.company.drone.exception.NotFoundException if drone not found
     */
    Drone broken(String droneId);

    /**
     * Updates drone location and returns current status and order.
     * <p>
     * Core operations:
     * <ul>
     *   <li>Update drone latitude/longitude</li>
     *   <li>Update drone lastHeartbeatAt timestamp</li>
     *   <li>If carrying order: update order.lastKnownLocation and recalculate ETA</li>
     * </ul>
     * </p>
     * <p>
     * Returns:
     * <ul>
     *   <li>drone: updated drone summary</li>
     *   <li>order: current order summary if assigned/in-transit, else null</li>
     * </ul>
     * </p>
     *
     * @param droneId the drone ID
     * @param location current drone location
     * @return heartbeat response with drone and optional order info
     * @throws com.company.drone.exception.NotFoundException if drone not found
     * @throws com.company.drone.exception.ValidationException if location coordinates invalid
     */
    HeartbeatResponse heartbeat(String droneId, LatLon location);

    /**
     * Retrieves the current order assigned to a drone.
     * <p>
     * Used by drones to check their assignment status.
     * </p>
     *
     * @param droneId the drone ID
     * @return optional containing the current order, or empty if none
     * @throws com.company.drone.exception.NotFoundException if drone not found
     */
    Optional<Order> getCurrentOrder(String droneId);

    /**
     * Lists all drones with pagination (admin only).
     *
     * @param pageable pagination and sorting parameters
     * @return page of drones
     */
    Page<Drone> adminListDrones(Pageable pageable);

    /**
     * Admin operation to mark a drone as broken.
     * <p>
     * Delegates to {@link #broken(String)} with same semantics.
     * </p>
     *
     * @param droneId the drone ID
     * @return the updated drone
     * @throws com.company.drone.exception.NotFoundException if drone not found
     */
    Drone adminMarkBroken(String droneId);

    /**
     * Admin operation to mark a drone as fixed (IDLE status).
     * <p>
     * Critical: Does NOT reclaim the drone's previous order. The order remains
     * in the pool for any IDLE drone to reserve.
     * </p>
     * <p>
     * Postconditions:
     * <ul>
     *   <li>Drone status changed to IDLE</li>
     *   <li>Drone.currentOrderId remains null (no reclaim)</li>
     * </ul>
     * </p>
     * <p>
     * Idempotent: calling on already IDLE drone returns current state.
     * </p>
     *
     * @param droneId the drone ID
     * @return the updated drone
     * @throws com.company.drone.exception.NotFoundException if drone not found
     */
    Drone adminMarkFixed(String droneId);

    /**
     * Finds a drone by ID without access control checks.
     * <p>
     * Used internally by other services.
     * </p>
     *
     * @param droneId the drone ID
     * @return optional containing the drone if found
     */
    Optional<Drone> findById(String droneId);
}
