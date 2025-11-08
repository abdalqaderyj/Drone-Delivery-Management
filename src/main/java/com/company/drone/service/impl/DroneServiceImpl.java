package com.company.drone.service.impl;

import com.company.drone.dto.response.DroneSummary;
import com.company.drone.dto.response.HeartbeatResponse;
import com.company.drone.dto.response.OrderSummary;
import com.company.drone.exception.ConflictException;
import com.company.drone.exception.NotFoundException;
import com.company.drone.exception.ValidationException;
import com.company.drone.mapper.DroneMapper;
import com.company.drone.mapper.OrderMapper;
import com.company.drone.model.embedded.HistoryEntry;
import com.company.drone.model.embedded.LatLon;
import com.company.drone.model.entity.Drone;
import com.company.drone.model.entity.Order;
import com.company.drone.model.enums.DroneStatus;
import com.company.drone.model.enums.OrderStatus;
import com.company.drone.repository.DroneRepository;
import com.company.drone.repository.OrderRepository;
import com.company.drone.service.DroneService;
import com.company.drone.service.util.LocationUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Implementation of {@link DroneService} for drone operations.
 * <p>
 * Implements all drone lifecycle operations with strict enforcement of business rules
 * and state machine transitions as defined in the TRD.
 * </p>
 * <p>
 * Key implementation details:
 * <ul>
 *   <li>Atomic reservation using MongoDB findAndModify</li>
 *   <li>Two-phase commit with compensation for reservation failures</li>
 *   <li>Proximity validation using Haversine distance</li>
 *   <li>Handoff semantics for broken drones</li>
 *   <li>ETA recalculation on heartbeat</li>
 *   <li>Idempotent operations where specified</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DroneServiceImpl implements DroneService {

    private final DroneRepository droneRepository;
    private final OrderRepository orderRepository;
    private final MongoTemplate mongoTemplate;
    private final LocationUtils locationUtils;
    private final DroneMapper droneMapper;
    private final OrderMapper orderMapper;

    @Override
    @Transactional
    public Optional<Order> reserve(String droneId) {
        if (droneId == null || droneId.trim().isEmpty()) {
            throw new IllegalArgumentException("Drone ID cannot be null or empty");
        }

        log.info("Drone attempting to reserve order: droneId={}", droneId);

        // Verify drone exists and is eligible
        Drone drone = droneRepository.findById(droneId)
                .orElseThrow(() -> new NotFoundException("DRONE_NOT_FOUND", "Drone not found: " + droneId));

        if (drone.getStatus() != DroneStatus.IDLE) {
            throw new ConflictException("DRONE_NOT_IDLE", 
                    "Drone must be IDLE to reserve orders. Current status: " + drone.getStatus());
        }

        if (drone.getCurrentOrderId() != null) {
            throw new ConflictException("DRONE_HAS_ORDER", 
                    "Drone already has an order assigned: " + drone.getCurrentOrderId());
        }

        // Atomic find-and-update for next available PENDING order (FIFO)
        Query query = new Query();
        query.addCriteria(Criteria.where("status").is(OrderStatus.PENDING.name())
                .and("assignedDroneId").isNull());
        query.with(Sort.by(Sort.Direction.ASC, "createdAt"));

        Instant now = Instant.now();
        Update update = new Update();
        update.set("status", OrderStatus.ASSIGNED.name());
        update.set("assignedDroneId", droneId);
        update.set("updatedAt", now);
        update.push("history", new HistoryEntry(OrderStatus.ASSIGNED.name(), now, null, "Reserved by drone"));

        Order order = mongoTemplate.findAndModify(query, update, Order.class);

        if (order == null) {
            log.info("No pending orders available for reservation: droneId={}", droneId);
            return Optional.empty();
        }

        // Update order object with new values for return
        order.setStatus(OrderStatus.ASSIGNED);
        order.setAssignedDroneId(droneId);
        order.setUpdatedAt(now);

        // Now update drone - use guard condition
        boolean droneUpdated = updateDroneForReservation(droneId, order.getId());
        
        if (!droneUpdated) {
            // Compensation: revert order back to PENDING
            compensateFailedReservation(order.getId(), droneId);
            throw new ConflictException("RESERVATION_FAILED", 
                    "Failed to update drone state. Order returned to pool.");
        }

        log.info("Order reserved successfully: orderId={}, droneId={}", order.getId(), droneId);
        return Optional.of(order);
    }

    @Override
    @Transactional
    public Order pickup(String droneId, LatLon droneLocation) {
        if (droneId == null || droneId.trim().isEmpty()) {
            throw new IllegalArgumentException("Drone ID cannot be null or empty");
        }
        if (droneLocation == null) {
            throw new IllegalArgumentException("Drone location cannot be null");
        }

        log.info("Drone picking up order: droneId={}, location={}", droneId, droneLocation);

        Drone drone = droneRepository.findById(droneId)
                .orElseThrow(() -> new NotFoundException("DRONE_NOT_FOUND", "Drone not found: " + droneId));

        if (drone.getCurrentOrderId() == null) {
            throw new ConflictException("NO_ASSIGNED_ORDER", "Drone has no assigned order");
        }

        Order order = orderRepository.findById(drone.getCurrentOrderId())
                .orElseThrow(() -> new NotFoundException("ORDER_NOT_FOUND", 
                        "Order not found: " + drone.getCurrentOrderId()));

        if (order.getStatus() != OrderStatus.ASSIGNED) {
            throw new ConflictException("INVALID_STATE", 
                    "Order must be ASSIGNED for pickup. Current status: " + order.getStatus());
        }

        // Determine pickup location (handoffLocation if set, else origin)
        LatLon pickupLocation = order.getHandoffLocation() != null ? 
                order.getHandoffLocation() : order.getOrigin();

        // Validate proximity
        if (!locationUtils.isWithinPickupRadius(droneLocation, pickupLocation)) {
            double distance = locationUtils.calculateDistance(droneLocation, pickupLocation);
            throw new ValidationException("PICKUP_TOO_FAR", 
                    String.format("Drone too far from pickup location. Distance: %.2f meters, Required: %.2f meters",
                            distance, locationUtils.getPickupRadiusMeters()));
        }

        // Update order to IN_TRANSIT
        Instant now = Instant.now();
        order.setStatus(OrderStatus.IN_TRANSIT);
        order.setLastKnownLocation(droneLocation);
        order.setEta(locationUtils.calculateEta(droneLocation, order.getDestination()));
        order.setUpdatedAt(now);
        order.addHistory(HistoryEntry.builder()
                .status(OrderStatus.IN_TRANSIT.name())
                .at(now)
                .location(droneLocation)
                .details("Picked up by drone")
                .build());

        order = orderRepository.save(order);
        log.info("Order picked up successfully: orderId={}, droneId={}", order.getId(), droneId);
        
        return order;
    }

    @Override
    @Transactional
    public Order delivered(String droneId) {
        if (droneId == null || droneId.trim().isEmpty()) {
            throw new IllegalArgumentException("Drone ID cannot be null or empty");
        }

        log.info("Drone marking order as delivered: droneId={}", droneId);

        Drone drone = droneRepository.findById(droneId)
                .orElseThrow(() -> new NotFoundException("DRONE_NOT_FOUND", "Drone not found: " + droneId));

        if (drone.getCurrentOrderId() == null) {
            throw new ConflictException("NO_ASSIGNED_ORDER", "Drone has no assigned order");
        }

        Order order = orderRepository.findById(drone.getCurrentOrderId())
                .orElseThrow(() -> new NotFoundException("ORDER_NOT_FOUND", 
                        "Order not found: " + drone.getCurrentOrderId()));

        // Idempotent: if already delivered, return current state
        if (order.getStatus() == OrderStatus.DELIVERED) {
            log.info("Order already delivered: orderId={}", order.getId());
            return order;
        }

        if (order.getStatus() != OrderStatus.IN_TRANSIT) {
            throw new ConflictException("INVALID_STATE", 
                    "Order must be IN_TRANSIT to mark as delivered. Current status: " + order.getStatus());
        }

        // Update order
        Instant now = Instant.now();
        order.setStatus(OrderStatus.DELIVERED);
        order.setAssignedDroneId(null);
        order.setUpdatedAt(now);
        order.addHistory(HistoryEntry.builder()
                .status(OrderStatus.DELIVERED.name())
                .at(now)
                .location(order.getLastKnownLocation())
                .details("Delivered successfully")
                .build());

        order = orderRepository.save(order);

        // Release drone
        drone.setStatus(DroneStatus.IDLE);
        drone.setCurrentOrderId(null);
        drone.setUpdatedAt(now);
        droneRepository.save(drone);

        log.info("Order delivered successfully: orderId={}, droneId={}", order.getId(), droneId);
        return order;
    }

    @Override
    @Transactional
    public Order failed(String droneId) {
        if (droneId == null || droneId.trim().isEmpty()) {
            throw new IllegalArgumentException("Drone ID cannot be null or empty");
        }

        log.info("Drone marking order as failed: droneId={}", droneId);

        Drone drone = droneRepository.findById(droneId)
                .orElseThrow(() -> new NotFoundException("DRONE_NOT_FOUND", "Drone not found: " + droneId));

        if (drone.getCurrentOrderId() == null) {
            throw new ConflictException("NO_ASSIGNED_ORDER", "Drone has no assigned order");
        }

        Order order = orderRepository.findById(drone.getCurrentOrderId())
                .orElseThrow(() -> new NotFoundException("ORDER_NOT_FOUND", 
                        "Order not found: " + drone.getCurrentOrderId()));

        // Idempotent: if already failed, return current state
        if (order.getStatus() == OrderStatus.FAILED) {
            log.info("Order already failed: orderId={}", order.getId());
            return order;
        }

        if (order.getStatus() != OrderStatus.IN_TRANSIT) {
            throw new ConflictException("INVALID_STATE", 
                    "Order must be IN_TRANSIT to mark as failed. Current status: " + order.getStatus());
        }

        // Update order (terminal state, does not reenter pool)
        Instant now = Instant.now();
        order.setStatus(OrderStatus.FAILED);
        order.setAssignedDroneId(null);
        order.setUpdatedAt(now);
        order.addHistory(HistoryEntry.builder()
                .status(OrderStatus.FAILED.name())
                .at(now)
                .location(order.getLastKnownLocation())
                .details("Delivery failed")
                .build());

        order = orderRepository.save(order);

        // Release drone
        drone.setStatus(DroneStatus.IDLE);
        drone.setCurrentOrderId(null);
        drone.setUpdatedAt(now);
        droneRepository.save(drone);

        log.info("Order marked as failed: orderId={}, droneId={}", order.getId(), droneId);
        return order;
    }

    @Override
    @Transactional
    public Drone broken(String droneId) {
        if (droneId == null || droneId.trim().isEmpty()) {
            throw new IllegalArgumentException("Drone ID cannot be null or empty");
        }

        log.info("Marking drone as broken: droneId={}", droneId);

        Drone drone = droneRepository.findById(droneId)
                .orElseThrow(() -> new NotFoundException("DRONE_NOT_FOUND", "Drone not found: " + droneId));

        // Idempotent: if already broken, return current state
        if (drone.getStatus() == DroneStatus.BROKEN) {
            log.info("Drone already broken: droneId={}", droneId);
            return drone;
        }

        Instant now = Instant.now();
        String currentOrderId = drone.getCurrentOrderId();

        // If drone has an order, handle handoff
        if (currentOrderId != null) {
            handleOrderHandoff(currentOrderId, drone);
        }

        // Mark drone as broken
        drone.setStatus(DroneStatus.BROKEN);
        drone.setCurrentOrderId(null);
        drone.setUpdatedAt(now);
        drone = droneRepository.save(drone);

        log.info("Drone marked as broken: droneId={}, hadOrder={}", droneId, currentOrderId != null);
        return drone;
    }

    @Override
    @Transactional
    public HeartbeatResponse heartbeat(String droneId, LatLon location) {
        if (droneId == null || droneId.trim().isEmpty()) {
            throw new IllegalArgumentException("Drone ID cannot be null or empty");
        }
        if (location == null) {
            throw new IllegalArgumentException("Location cannot be null");
        }

        log.debug("Heartbeat received: droneId={}, location={}", droneId, location);

        Drone drone = droneRepository.findById(droneId)
                .orElseThrow(() -> new NotFoundException("DRONE_NOT_FOUND", "Drone not found: " + droneId));

        Instant now = Instant.now();
        
        // Update drone location and heartbeat timestamp
        drone.setLatitude(location.getLat());
        drone.setLongitude(location.getLon());
        drone.setLastHeartbeatAt(now);
        drone.setUpdatedAt(now);
        drone = droneRepository.save(drone);

        // If drone has an order, update order location and ETA
        Order order = null;
        if (drone.getCurrentOrderId() != null) {
            Optional<Order> orderOpt = orderRepository.findById(drone.getCurrentOrderId());
            if (orderOpt.isPresent()) {
                order = orderOpt.get();
                if (order.getStatus() == OrderStatus.IN_TRANSIT) {
                    order.setLastKnownLocation(location);
                    order.setEta(locationUtils.calculateEta(location, order.getDestination()));
                    order.setUpdatedAt(now);
                    order = orderRepository.save(order);
                }
            }
        }

        // Build response
        DroneSummary droneSummary = droneMapper.toSummary(drone);
        OrderSummary orderSummary = order != null ? orderMapper.toSummary(order) : null;

        return HeartbeatResponse.builder()
                .drone(droneSummary)
                .order(orderSummary)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> getCurrentOrder(String droneId) {
        if (droneId == null || droneId.trim().isEmpty()) {
            throw new IllegalArgumentException("Drone ID cannot be null or empty");
        }

        Drone drone = droneRepository.findById(droneId)
                .orElseThrow(() -> new NotFoundException("DRONE_NOT_FOUND", "Drone not found: " + droneId));

        if (drone.getCurrentOrderId() == null) {
            return Optional.empty();
        }

        return orderRepository.findById(drone.getCurrentOrderId());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Drone> adminListDrones(Pageable pageable) {
        return droneRepository.findAll(pageable);
    }

    @Override
    @Transactional
    public Drone adminMarkBroken(String droneId) {
        return broken(droneId);
    }

    @Override
    @Transactional
    public Drone adminMarkFixed(String droneId) {
        if (droneId == null || droneId.trim().isEmpty()) {
            throw new IllegalArgumentException("Drone ID cannot be null or empty");
        }

        log.info("Admin marking drone as fixed: droneId={}", droneId);

        Drone drone = droneRepository.findById(droneId)
                .orElseThrow(() -> new NotFoundException("DRONE_NOT_FOUND", "Drone not found: " + droneId));

        // Idempotent: if already IDLE, return current state
        if (drone.getStatus() == DroneStatus.IDLE) {
            log.info("Drone already fixed (IDLE): droneId={}", droneId);
            return drone;
        }

        // Mark as fixed (IDLE), do NOT reclaim previous order
        drone.setStatus(DroneStatus.IDLE);
        drone.setCurrentOrderId(null);  // Explicitly ensure no order
        drone.setUpdatedAt(Instant.now());
        drone = droneRepository.save(drone);

        log.info("Drone marked as fixed: droneId={}", droneId);
        return drone;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Drone> findById(String droneId) {
        return droneRepository.findById(droneId);
    }

    /**
     * Atomically updates drone for successful reservation.
     *
     * @param droneId the drone ID
     * @param orderId the order ID
     * @return true if update successful, false otherwise
     */
    private boolean updateDroneForReservation(String droneId, String orderId) {
        Query query = new Query();
        query.addCriteria(Criteria.where("_id").is(droneId)
                .and("status").is(DroneStatus.IDLE.name())
                .and("currentOrderId").isNull());

        Update update = new Update();
        update.set("status", DroneStatus.DELIVERING.name());
        update.set("currentOrderId", orderId);
        update.set("updatedAt", Instant.now());

        Drone result = mongoTemplate.findAndModify(query, update, Drone.class);
        return result != null;
    }

    /**
     * Compensates for failed reservation by reverting order to PENDING.
     *
     * @param orderId the order ID
     * @param droneId the drone ID that failed
     */
    private void compensateFailedReservation(String orderId, String droneId) {
        log.warn("Compensating failed reservation: orderId={}, droneId={}", orderId, droneId);
        
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (orderOpt.isPresent()) {
            Order order = orderOpt.get();
            Instant now = Instant.now();
            order.setStatus(OrderStatus.PENDING);
            order.setAssignedDroneId(null);
            order.setUpdatedAt(now);
            order.addHistory(HistoryEntry.builder()
                    .status(OrderStatus.PENDING.name())
                    .at(now)
                    .details("Reservation failed - returned to pool")
                    .build());
            orderRepository.save(order);
        }
    }

    /**
     * Handles order handoff when a drone breaks.
     * Sets handoffLocation and returns order to PENDING status.
     *
     * @param orderId the order ID
     * @param drone the broken drone
     */
    private void handleOrderHandoff(String orderId, Drone drone) {
        log.info("Handling order handoff: orderId={}, droneId={}", orderId, drone.getId());
        
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (orderOpt.isPresent()) {
            Order order = orderOpt.get();
            
            // Only handoff if ASSIGNED or IN_TRANSIT
            if (order.getStatus() == OrderStatus.ASSIGNED || order.getStatus() == OrderStatus.IN_TRANSIT) {
                Instant now = Instant.now();
                
                // Set handoff location to drone's last known location
                LatLon handoffLocation = new LatLon(drone.getLatitude(), drone.getLongitude());
                
                order.setStatus(OrderStatus.PENDING);
                order.setHandoffLocation(handoffLocation);
                order.setAssignedDroneId(null);
                order.setUpdatedAt(now);
                order.addHistory(HistoryEntry.builder()
                        .status(OrderStatus.PENDING.name())
                        .at(now)
                        .location(handoffLocation)
                        .details("Drone broke - order released for handoff")
                        .build());
                
                orderRepository.save(order);
                log.info("Order handoff completed: orderId={}, handoffLocation={}", orderId, handoffLocation);
            }
        }
    }
}
