package com.company.drone.service;

import com.company.drone.model.embedded.LatLon;
import com.company.drone.model.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * Service interface for order management operations.
 * <p>
 * Handles order lifecycle including creation, cancellation, updates, and retrieval.
 * Enforces business rules for state transitions and access control.
 * </p>
 * <p>
 * Key responsibilities:
 * <ul>
 *   <li>Order creation by endusers with validation</li>
 *   <li>Order cancellation (only PENDING or ASSIGNED status)</li>
 *   <li>Order retrieval with ownership checks</li>
 *   <li>Admin operations (bulk list, update origin/destination)</li>
 *   <li>State transition validation</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
public interface OrderService {

    /**
     * Creates a new order for the given user.
     * <p>
     * Preconditions:
     * <ul>
     *   <li>Origin and destination must be valid coordinates</li>
     *   <li>Origin and destination must not be identical (within 1m threshold)</li>
     * </ul>
     * </p>
     * <p>
     * Postconditions:
     * <ul>
     *   <li>Order created with status PENDING</li>
     *   <li>createdByUserId set to userId</li>
     *   <li>assignedDroneId is null</li>
     *   <li>History entry added for creation</li>
     * </ul>
     * </p>
     *
     * @param userId the ID of the user creating the order
     * @param origin the pickup location
     * @param destination the delivery location
     * @return the created order
     * @throws com.company.drone.exception.ValidationException if origin equals destination or coordinates invalid
     * @throws IllegalArgumentException if userId, origin, or destination is null
     */
    Order createOrder(String userId, LatLon origin, LatLon destination);

    /**
     * Cancels an order if it has not been picked up yet.
     * <p>
     * Business rules:
     * <ul>
     *   <li>Only the order creator (enduser) can cancel their own orders</li>
     *   <li>Can only cancel if status is PENDING or ASSIGNED</li>
     *   <li>If ASSIGNED, clears drone assignment and sets drone back to IDLE</li>
     *   <li>Cannot cancel once status is IN_TRANSIT, DELIVERED, FAILED, or already CANCELLED</li>
     * </ul>
     * </p>
     *
     * @param userId the ID of the user attempting to cancel
     * @param orderId the ID of the order to cancel
     * @throws com.company.drone.exception.NotFoundException if order not found
     * @throws com.company.drone.exception.ForbiddenException if user does not own the order
     * @throws com.company.drone.exception.ConflictException if order status does not allow cancellation
     */
    void cancelOrder(String userId, String orderId);

    /**
     * Retrieves an order with ownership validation.
     * <p>
     * Access control:
     * <ul>
     *   <li>ENDUSER: can only retrieve their own orders (createdByUserId == userId)</li>
     *   <li>ADMIN: can retrieve any order</li>
     *   <li>DRONE: uses separate drone service methods</li>
     * </ul>
     * </p>
     *
     * @param userId the ID of the requesting user
     * @param orderId the ID of the order to retrieve
     * @param isAdmin whether the requesting user is an admin
     * @return the order if found and accessible
     * @throws com.company.drone.exception.NotFoundException if order not found or not accessible
     */
    Order getOrderForRequester(String userId, String orderId, boolean isAdmin);

    /**
     * Lists all orders with optional filtering (admin only).
     * <p>
     * Supports filtering by:
     * <ul>
     *   <li>Status (PENDING, ASSIGNED, IN_TRANSIT, etc.)</li>
     *   <li>Date range (createdAt between from and to)</li>
     * </ul>
     * </p>
     * <p>
     * Supports sorting and pagination via {@link Pageable}.
     * </p>
     *
     * @param status optional status filter
     * @param pageable pagination and sorting parameters
     * @return page of orders matching criteria
     */
    Page<Order> adminListOrders(String status, Pageable pageable);

    /**
     * Updates origin and/or destination of an order (admin only).
     * <p>
     * Business rules:
     * <ul>
     *   <li>Can only update when status is PENDING or ASSIGNED</li>
     *   <li>Cannot update terminal states (DELIVERED, FAILED, CANCELLED)</li>
     *   <li>Cannot update IN_TRANSIT orders</li>
     *   <li>At least one of origin or destination must be provided</li>
     *   <li>If provided, new coordinates must be valid</li>
     *   <li>Origin and destination must not be identical</li>
     * </ul>
     * </p>
     * <p>
     * If the order is ASSIGNED and destination changes, ETA should be recalculated
     * on the next heartbeat.
     * </p>
     *
     * @param orderId the ID of the order to update
     * @param newOrigin optional new origin location
     * @param newDestination optional new destination location
     * @return the updated order
     * @throws com.company.drone.exception.NotFoundException if order not found
     * @throws com.company.drone.exception.ConflictException if order status does not allow updates
     * @throws com.company.drone.exception.ValidationException if new coordinates are invalid or identical
     */
    Order adminUpdateOrder(String orderId, LatLon newOrigin, LatLon newDestination);

    /**
     * Retrieves an order by ID without access control checks.
     * <p>
     * Used internally by other services (e.g., DroneService).
     * </p>
     *
     * @param orderId the order ID
     * @return optional containing the order if found
     */
    Optional<Order> findById(String orderId);
}
