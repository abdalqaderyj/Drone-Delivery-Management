package com.company.drone.controller;

import com.company.drone.dto.request.LocationRequest;
import com.company.drone.dto.response.DroneSummary;
import com.company.drone.dto.response.HeartbeatResponse;
import com.company.drone.dto.response.OrderSummary;
import com.company.drone.mapper.DroneMapper;
import com.company.drone.mapper.OrderMapper;
import com.company.drone.model.entity.Drone;
import com.company.drone.model.entity.Order;
import com.company.drone.service.DroneService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

/**
 * REST controller for drone operations.
 * <p>
 * Provides endpoints for:
 * <ul>
 *   <li>Reserving orders from the queue</li>
 *   <li>Picking up orders with proximity validation</li>
 *   <li>Marking orders as delivered or failed</li>
 *   <li>Reporting drone breakage with automatic handoff</li>
 *   <li>Sending heartbeat location updates</li>
 *   <li>Getting current order assignment</li>
 * </ul>
 * </p>
 * <p>
 * Access control:
 * <ul>
 *   <li>All endpoints require ROLE_DRONE</li>
 *   <li>Path parameter {id} must match JWT subject (drone ID)</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@RestController
@RequestMapping("/drones")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Drones", description = "Drone operation endpoints")
@SecurityRequirement(name = "Bearer Authentication")
public class DroneController {

    private final DroneService droneService;
    private final OrderMapper orderMapper;
    private final DroneMapper droneMapper;

    /**
     * Reserves the next available order for the drone.
     * <p>
     * Uses FIFO policy: oldest PENDING order is assigned.
     * Returns 204 if no orders available.
     * </p>
     *
     * @param droneId the drone ID
     * @param authentication the authenticated drone
     * @return the reserved order, or 204 if none available
     */
    @PostMapping("/{id}/reserve")
    @PreAuthorize("#droneId == authentication.name")
    @Operation(
            summary = "Reserve next available order",
            description = "Atomically reserves the oldest PENDING order for this drone. " +
                          "Returns 204 if no orders available. Drone must be IDLE."
    )
    public ResponseEntity<OrderSummary> reserve(
            @PathVariable("id") String droneId,
            Authentication authentication) {
        
        log.info("Drone reserving order: droneId={}", droneId);
        
        Optional<Order> order = droneService.reserve(droneId);
        
        if (order.isEmpty()) {
            log.info("No orders available for reservation: droneId={}", droneId);
            return ResponseEntity.noContent().build();
        }
        
        OrderSummary response = orderMapper.toSummary(order.get());
        return ResponseEntity.ok(response);
    }

    /**
     * Marks the assigned order as picked up.
     * <p>
     * Validates drone is within pickup radius (default 100m) of the pickup location.
     * Pickup location is handoffLocation if set, otherwise origin.
     * </p>
     *
     * @param droneId the drone ID
     * @param request location request with current drone position
     * @param authentication the authenticated drone
     * @return the updated order
     */
    @PostMapping("/{id}/pickup")
    @PreAuthorize("#droneId == authentication.name")
    @Operation(
            summary = "Pick up assigned order",
            description = "Marks order as picked up after validating drone proximity to pickup location. " +
                          "Changes order status to IN_TRANSIT and calculates ETA."
    )
    public ResponseEntity<OrderSummary> pickup(
            @PathVariable("id") String droneId,
            @Valid @RequestBody LocationRequest request,
            Authentication authentication) {
        
        log.info("Drone picking up order: droneId={}", droneId);
        
        Order order = droneService.pickup(droneId, request.toLatLon());
        OrderSummary response = orderMapper.toSummary(order);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Marks the order as successfully delivered.
     * <p>
     * Releases the drone back to IDLE status and clears the order assignment.
     * Idempotent operation.
     * </p>
     *
     * @param droneId the drone ID
     * @param authentication the authenticated drone
     * @return the delivered order
     */
    @PostMapping("/{id}/delivered")
    @PreAuthorize("#droneId == authentication.name")
    @Operation(
            summary = "Mark order as delivered",
            description = "Marks the current order as successfully delivered. " +
                          "Drone is released to IDLE status. Idempotent operation."
    )
    public ResponseEntity<OrderSummary> delivered(
            @PathVariable("id") String droneId,
            Authentication authentication) {
        
        log.info("Drone marking order as delivered: droneId={}", droneId);
        
        Order order = droneService.delivered(droneId);
        OrderSummary response = orderMapper.toSummary(order);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Marks the order as failed (terminal state).
     * <p>
     * Releases the drone back to IDLE status. Failed orders do not reenter the pool.
     * Idempotent operation.
     * </p>
     *
     * @param droneId the drone ID
     * @param authentication the authenticated drone
     * @return the failed order
     */
    @PostMapping("/{id}/failed")
    @PreAuthorize("#droneId == authentication.name")
    @Operation(
            summary = "Mark order as failed",
            description = "Marks the current order as failed (terminal state). " +
                          "Drone is released to IDLE. Failed orders do not reenter the pool."
    )
    public ResponseEntity<OrderSummary> failed(
            @PathVariable("id") String droneId,
            Authentication authentication) {
        
        log.info("Drone marking order as failed: droneId={}", droneId);
        
        Order order = droneService.failed(droneId);
        OrderSummary response = orderMapper.toSummary(order);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Reports drone as broken and handles order handoff.
     * <p>
     * If drone has an order, it is returned to PENDING with handoffLocation set.
     * Drone status set to BROKEN. Even if later fixed, the order is not reclaimed.
     * Idempotent operation.
     * </p>
     *
     * @param droneId the drone ID
     * @param authentication the authenticated drone
     * @return the updated drone status
     */
    @PostMapping("/{id}/broken")
    @PreAuthorize("#droneId == authentication.name")
    @Operation(
            summary = "Report drone as broken",
            description = "Marks drone as broken. If carrying an order, it is returned to PENDING " +
                          "with handoffLocation for another drone to pick up. " +
                          "Even if drone is later fixed, it does not reclaim the order."
    )
    public ResponseEntity<DroneSummary> broken(
            @PathVariable("id") String droneId,
            Authentication authentication) {
        
        log.info("Drone reporting broken: droneId={}", droneId);
        
        Drone drone = droneService.broken(droneId);
        DroneSummary response = droneMapper.toSummary(drone);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Updates drone location and returns current status.
     * <p>
     * Updates drone location, lastHeartbeatAt timestamp, and if carrying an order,
     * updates order lastKnownLocation and recalculates ETA.
     * </p>
     *
     * @param droneId the drone ID
     * @param request location request with current position
     * @param authentication the authenticated drone
     * @return heartbeat response with drone status and optional order info
     */
    @PostMapping("/{id}/heartbeat")
    @PreAuthorize("#droneId == authentication.name")
    @Operation(
            summary = "Send heartbeat with location update",
            description = "Updates drone location and timestamp. If carrying an order, " +
                          "updates order location and recalculates ETA. " +
                          "Returns current drone status and order information."
    )
    public ResponseEntity<HeartbeatResponse> heartbeat(
            @PathVariable("id") String droneId,
            @Valid @RequestBody LocationRequest request,
            Authentication authentication) {
        
        log.debug("Heartbeat: droneId={}", droneId);
        
        HeartbeatResponse response = droneService.heartbeat(droneId, request.toLatLon());
        
        return ResponseEntity.ok(response);
    }

    /**
     * Gets the drone's current order assignment.
     * <p>
     * Returns 204 if no order assigned.
     * </p>
     *
     * @param droneId the drone ID
     * @param authentication the authenticated drone
     * @return the current order, or 204 if none
     */
    @GetMapping("/{id}/order")
    @PreAuthorize("#droneId == authentication.name")
    @Operation(
            summary = "Get current order assignment",
            description = "Returns the order currently assigned to this drone. " +
                          "Returns 204 if no order assigned."
    )
    public ResponseEntity<OrderSummary> getCurrentOrder(
            @PathVariable("id") String droneId,
            Authentication authentication) {
        
        log.info("Getting current order: droneId={}", droneId);
        
        Optional<Order> order = droneService.getCurrentOrder(droneId);
        
        if (order.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        
        OrderSummary response = orderMapper.toSummary(order.get());
        return ResponseEntity.ok(response);
    }
}
