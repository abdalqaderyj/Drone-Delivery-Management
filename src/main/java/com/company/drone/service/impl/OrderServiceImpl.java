package com.company.drone.service.impl;

import com.company.drone.exception.ConflictException;
import com.company.drone.exception.ForbiddenException;
import com.company.drone.exception.NotFoundException;
import com.company.drone.exception.ValidationException;
import com.company.drone.model.embedded.HistoryEntry;
import com.company.drone.model.embedded.LatLon;
import com.company.drone.model.entity.Drone;
import com.company.drone.model.entity.Order;
import com.company.drone.model.enums.DroneStatus;
import com.company.drone.model.enums.OrderStatus;
import com.company.drone.repository.DroneRepository;
import com.company.drone.repository.OrderRepository;
import com.company.drone.service.OrderService;
import com.company.drone.service.util.LocationUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Implementation of {@link OrderService} for order management operations.
 * <p>
 * Handles the complete order lifecycle from creation through delivery or cancellation,
 * enforcing all business rules and state transitions defined in the TRD.
 * </p>
 * <p>
 * SOLID principles applied:
 * <ul>
 *   <li>Single Responsibility: Focused solely on order business logic</li>
 *   <li>Open/Closed: Extensible through strategy patterns for validation</li>
 *   <li>Liskov Substitution: Implements OrderService contract completely</li>
 *   <li>Interface Segregation: Clean, focused interface methods</li>
 *   <li>Dependency Inversion: Depends on abstractions (repositories, utilities)</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final DroneRepository droneRepository;
    private final LocationUtils locationUtils;

    private static final double LOCATION_EQUALITY_THRESHOLD_METERS = 1.0;

    @Override
    @Transactional
    public Order createOrder(String userId, LatLon origin, LatLon destination) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be null or empty");
        }
        if (origin == null) {
            throw new IllegalArgumentException("Origin cannot be null");
        }
        if (destination == null) {
            throw new IllegalArgumentException("Destination cannot be null");
        }

        // Validate origin and destination are not identical
        validateLocationsNotIdentical(origin, destination);

        log.info("Creating order for user: userId={}, origin={}, destination={}", 
                userId, origin, destination);

        Instant now = Instant.now();
        
        Order order = Order.builder()
                .createdByUserId(userId)
                .status(OrderStatus.PENDING)
                .origin(origin)
                .destination(destination)
                .createdAt(now)
                .updatedAt(now)
                .build();

        // Add creation history entry
        order.addHistory(HistoryEntry.builder()
                .status(OrderStatus.PENDING.name())
                .at(now)
                .details("Order created by user")
                .build());

        Order savedOrder = orderRepository.save(order);
        
        log.info("Order created successfully: orderId={}", savedOrder.getId());
        
        return savedOrder;
    }

    @Override
    @Transactional
    public void cancelOrder(String userId, String orderId) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be null or empty");
        }
        if (orderId == null || orderId.trim().isEmpty()) {
            throw new IllegalArgumentException("Order ID cannot be null or empty");
        }

        log.info("Cancelling order: orderId={}, userId={}", orderId, userId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("ORDER_NOT_FOUND", "Order not found: " + orderId));

        // Verify ownership
        if (!order.getCreatedByUserId().equals(userId)) {
            log.warn("User {} attempted to cancel order {} owned by {}", 
                    userId, orderId, order.getCreatedByUserId());
            throw new ForbiddenException("FORBIDDEN", "You can only cancel your own orders");
        }

        // Verify order can be cancelled (only PENDING or ASSIGNED)
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.ASSIGNED) {
            throw new ConflictException("INVALID_STATE", "Order cannot be cancelled in status: " + order.getStatus());
        }

        // If ASSIGNED, clear drone assignment
        if (order.getStatus() == OrderStatus.ASSIGNED && order.getAssignedDroneId() != null) {
            releaseDrone(order.getAssignedDroneId());
        }

        // Update order status
        Instant now = Instant.now();
        order.setStatus(OrderStatus.CANCELLED);
        order.setAssignedDroneId(null);
        order.setUpdatedAt(now);
        order.addHistory(HistoryEntry.builder()
                .status(OrderStatus.CANCELLED.name())
                .at(now)
                .details("Cancelled by user")
                .build());

        orderRepository.save(order);
        
        log.info("Order cancelled successfully: orderId={}", orderId);
    }

    @Override
    @Transactional(readOnly = true)
    public Order getOrderForRequester(String userId, String orderId, boolean isAdmin) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be null or empty");
        }
        if (orderId == null || orderId.trim().isEmpty()) {
            throw new IllegalArgumentException("Order ID cannot be null or empty");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("ORDER_NOT_FOUND", "Order not found: " + orderId));

        // Check ownership if not admin
        if (!isAdmin && !order.getCreatedByUserId().equals(userId)) {
            log.warn("User {} attempted to access order {} owned by {}", 
                    userId, orderId, order.getCreatedByUserId());
            throw new NotFoundException("ORDER_NOT_FOUND", "Order not found: " + orderId);  // Leak-safe 404
        }

        return order;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Order> adminListOrders(String status, Pageable pageable) {
        if (status == null || status.trim().isEmpty()) {
            return orderRepository.findAll(pageable);
        }

        try {
            OrderStatus orderStatus = OrderStatus.valueOf(status.toUpperCase());
            return orderRepository.findByStatus(orderStatus, pageable);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("INVALID_STATUS", "Invalid status: " + status);
        }
    }

    @Override
    @Transactional
    public Order adminUpdateOrder(String orderId, LatLon newOrigin, LatLon newDestination) {
        if (orderId == null || orderId.trim().isEmpty()) {
            throw new IllegalArgumentException("Order ID cannot be null or empty");
        }
        if (newOrigin == null && newDestination == null) {
            throw new IllegalArgumentException("At least one of origin or destination must be provided");
        }

        log.info("Admin updating order: orderId={}, newOrigin={}, newDestination={}", 
                orderId, newOrigin, newDestination);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("ORDER_NOT_FOUND", "Order not found: " + orderId));

        // Can only update PENDING or ASSIGNED orders
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.ASSIGNED) {
            throw new ConflictException("INVALID_STATE", "Cannot update order in status: " + order.getStatus());
        }

        Instant now = Instant.now();
        boolean changed = false;

        // Update origin if provided
        if (newOrigin != null) {
            order.setOrigin(newOrigin);
            changed = true;
        }

        // Update destination if provided
        if (newDestination != null) {
            order.setDestination(newDestination);
            changed = true;
        }

        // Validate final origin and destination are not identical
        validateLocationsNotIdentical(order.getOrigin(), order.getDestination());

        if (changed) {
            order.setUpdatedAt(now);
            order.addHistory(HistoryEntry.builder()
                    .status(order.getStatus().name())
                    .at(now)
                    .details("Admin updated origin/destination")
                    .build());

            order = orderRepository.save(order);
            log.info("Order updated successfully: orderId={}", orderId);
        }

        return order;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findById(String orderId) {
        return orderRepository.findById(orderId);
    }

    /**
     * Validates that two locations are not identical (within threshold).
     *
     * @param loc1 first location
     * @param loc2 second location
     * @throws ValidationException if locations are identical
     */
    private void validateLocationsNotIdentical(LatLon loc1, LatLon loc2) {
        double distance = locationUtils.calculateDistance(loc1, loc2);
        if (distance <= LOCATION_EQUALITY_THRESHOLD_METERS) {
            throw new ValidationException("ORIGIN_EQUALS_DEST", "Origin and destination cannot be identical");
        }
    }

    /**
     * Releases a drone from its current assignment, setting it back to IDLE.
     *
     * @param droneId the drone ID to release
     */
    private void releaseDrone(String droneId) {
        Optional<Drone> droneOpt = droneRepository.findById(droneId);
        if (droneOpt.isPresent()) {
            Drone drone = droneOpt.get();
            drone.setStatus(DroneStatus.IDLE);
            drone.setCurrentOrderId(null);
            drone.setUpdatedAt(Instant.now());
            droneRepository.save(drone);
            log.info("Released drone from assignment: droneId={}", droneId);
        } else {
            log.warn("Drone not found when releasing: droneId={}", droneId);
        }
    }
}
