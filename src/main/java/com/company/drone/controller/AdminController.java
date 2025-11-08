package com.company.drone.controller;

import com.company.drone.dto.request.UpdateOrderRequest;
import com.company.drone.dto.response.DroneSummary;
import com.company.drone.dto.response.OrderSummary;
import com.company.drone.dto.response.PagedResponse;
import com.company.drone.mapper.DroneMapper;
import com.company.drone.mapper.OrderMapper;
import com.company.drone.model.entity.Drone;
import com.company.drone.model.entity.Order;
import com.company.drone.service.DroneService;
import com.company.drone.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.stream.Collectors;

/**
 * REST controller for admin operations.
 * <p>
 * Provides endpoints for:
 * <ul>
 *   <li>Listing all orders with filtering and pagination</li>
 *   <li>Updating order origin/destination (for PENDING or ASSIGNED orders)</li>
 *   <li>Listing all drones with pagination</li>
 *   <li>Marking drones as broken or fixed</li>
 * </ul>
 * </p>
 * <p>
 * Access control:
 * <ul>
 *   <li>All endpoints require ROLE_ADMIN</li>
 *   <li>Admins have full access to all orders and drones</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin", description = "Admin management endpoints for orders and drones")
@SecurityRequirement(name = "Bearer Authentication")
public class AdminController {

    private final OrderService orderService;
    private final DroneService droneService;
    private final OrderMapper orderMapper;
    private final DroneMapper droneMapper;

    /**
     * Lists all orders with optional filtering and pagination.
     * <p>
     * Supports filtering by status and pagination/sorting.
     * </p>
     *
     * @param status optional status filter (e.g., "PENDING", "IN_TRANSIT")
     * @param page page number (zero-based, default 0)
     * @param size page size (default 50)
     * @param sort sort field and direction (e.g., "createdAt,desc")
     * @return paged response containing order summaries
     */
    @GetMapping("/orders")
    @Operation(
            summary = "List all orders",
            description = "Returns a paginated list of all orders with optional filtering by status. " +
                          "Admins can see all orders regardless of creator."
    )
    public ResponseEntity<PagedResponse<OrderSummary>> listOrders(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        
        log.info("Admin listing orders: status={}, page={}, size={}", status, page, size);
        
        // Parse sort parameter
        String[] sortParts = sort.split(",");
        Sort sortObj = sortParts.length > 1 && sortParts[1].equalsIgnoreCase("desc")
                ? Sort.by(Sort.Direction.DESC, sortParts[0])
                : Sort.by(Sort.Direction.ASC, sortParts[0]);
        
        Pageable pageable = PageRequest.of(page, size, sortObj);
        
        Page<Order> orderPage = orderService.adminListOrders(status, pageable);
        
        PagedResponse<OrderSummary> response = PagedResponse.<OrderSummary>builder()
                .content(orderPage.getContent().stream()
                        .map(orderMapper::toSummary)
                        .collect(Collectors.toList()))
                .page(orderPage.getNumber())
                .size(orderPage.getSize())
                .totalElements(orderPage.getTotalElements())
                .totalPages(orderPage.getTotalPages())
                .build();
        
        return ResponseEntity.ok(response);
    }

    /**
     * Updates origin and/or destination of an order.
     * <p>
     * Can only update orders with status PENDING or ASSIGNED.
     * Cannot update orders that are IN_TRANSIT or in terminal states.
     * </p>
     *
     * @param orderId the order ID
     * @param request update request with optional new origin and/or destination
     * @return the updated order summary
     */
    @PutMapping("/orders/{id}")
    @Operation(
            summary = "Update order origin/destination",
            description = "Updates the origin and/or destination of an order. " +
                          "Can only update orders with status PENDING or ASSIGNED. " +
                          "At least one of origin or destination must be provided."
    )
    public ResponseEntity<OrderSummary> updateOrder(
            @PathVariable("id") String orderId,
            @Valid @RequestBody UpdateOrderRequest request) {
        
        log.info("Admin updating order: orderId={}", orderId);
        
        Order order = orderService.adminUpdateOrder(orderId, request.getOrigin(), request.getDestination());
        OrderSummary response = orderMapper.toSummary(order);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Lists all drones with pagination.
     *
     * @param page page number (zero-based, default 0)
     * @param size page size (default 50)
     * @param sort sort field and direction (e.g., "name,asc")
     * @return paged response containing drone summaries
     */
    @GetMapping("/drones")
    @Operation(
            summary = "List all drones",
            description = "Returns a paginated list of all drones in the system with their current status and location."
    )
    public ResponseEntity<PagedResponse<DroneSummary>> listDrones(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(defaultValue = "name,asc") String sort) {
        
        log.info("Admin listing drones: page={}, size={}", page, size);
        
        // Parse sort parameter
        String[] sortParts = sort.split(",");
        Sort sortObj = sortParts.length > 1 && sortParts[1].equalsIgnoreCase("desc")
                ? Sort.by(Sort.Direction.DESC, sortParts[0])
                : Sort.by(Sort.Direction.ASC, sortParts[0]);
        
        Pageable pageable = PageRequest.of(page, size, sortObj);
        
        Page<Drone> dronePage = droneService.adminListDrones(pageable);
        
        PagedResponse<DroneSummary> response = PagedResponse.<DroneSummary>builder()
                .content(dronePage.getContent().stream()
                        .map(droneMapper::toSummary)
                        .collect(Collectors.toList()))
                .page(dronePage.getNumber())
                .size(dronePage.getSize())
                .totalElements(dronePage.getTotalElements())
                .totalPages(dronePage.getTotalPages())
                .build();
        
        return ResponseEntity.ok(response);
    }

    /**
     * Marks a drone as broken.
     * <p>
     * If the drone has an assigned order, it is returned to PENDING status
     * with handoffLocation set for another drone to pick up.
     * </p>
     *
     * @param droneId the drone ID
     * @return the updated drone summary
     */
    @PostMapping("/drones/{id}/broken")
    @Operation(
            summary = "Mark drone as broken",
            description = "Marks a drone as broken. If carrying an order, the order is returned to PENDING " +
                          "with handoffLocation for another drone to pick up. Idempotent operation."
    )
    public ResponseEntity<DroneSummary> markDroneBroken(@PathVariable("id") String droneId) {
        log.info("Admin marking drone as broken: droneId={}", droneId);
        
        Drone drone = droneService.adminMarkBroken(droneId);
        DroneSummary response = droneMapper.toSummary(drone);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Marks a drone as fixed (sets status to IDLE).
     * <p>
     * Important: The drone does NOT reclaim its previous order.
     * The order remains in the pool for any IDLE drone to reserve.
     * </p>
     *
     * @param droneId the drone ID
     * @return the updated drone summary
     */
    @PostMapping("/drones/{id}/fixed")
    @Operation(
            summary = "Mark drone as fixed",
            description = "Marks a drone as fixed (IDLE status). " +
                          "The drone does NOT reclaim its previous order - it remains available for any IDLE drone. " +
                          "Idempotent operation."
    )
    public ResponseEntity<DroneSummary> markDroneFixed(@PathVariable("id") String droneId) {
        log.info("Admin marking drone as fixed: droneId={}", droneId);
        
        Drone drone = droneService.adminMarkFixed(droneId);
        DroneSummary response = droneMapper.toSummary(drone);
        
        return ResponseEntity.ok(response);
    }
}
