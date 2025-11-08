package com.company.drone.controller;

import com.company.drone.dto.request.CreateOrderRequest;
import com.company.drone.dto.response.OrderSummary;
import com.company.drone.mapper.OrderMapper;
import com.company.drone.model.entity.Order;
import com.company.drone.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for order operations (enduser endpoints).
 * <p>
 * Provides endpoints for:
 * <ul>
 *   <li>Creating new delivery orders</li>
 *   <li>Retrieving order details with status, location, and ETA</li>
 *   <li>Canceling orders (if not yet picked up)</li>
 * </ul>
 * </p>
 * <p>
 * Access control:
 * <ul>
 *   <li>All endpoints require ROLE_ENDUSER</li>
 *   <li>Endusers can only access their own orders</li>
 *   <li>Order ownership is validated at service layer</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Orders", description = "Order management endpoints for endusers")
@SecurityRequirement(name = "Bearer Authentication")
public class OrderController {

    private final OrderService orderService;
    private final OrderMapper orderMapper;

    /**
     * Creates a new delivery order.
     * <p>
     * The order is created with PENDING status and will be assigned to
     * an available drone when one calls the reserve endpoint.
     * </p>
     *
     * @param request order creation request with origin and destination
     * @param authentication the authenticated user
     * @return the created order summary
     */
    @PostMapping
    @Operation(
            summary = "Create a new delivery order",
            description = "Creates a new order with PENDING status. The order will be assigned to a drone when available."
    )
    public ResponseEntity<OrderSummary> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication) {
        
        String userId = authentication.getName(); // JWT subject (user ID)
        
        log.info("Creating order for user: userId={}", userId);
        
        Order order = orderService.createOrder(userId, request.getOrigin(), request.getDestination());
        OrderSummary response = orderMapper.toSummary(order);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retrieves order details including current status, location, and ETA.
     * <p>
     * Endusers can only retrieve their own orders.
     * </p>
     *
     * @param orderId the order ID
     * @param authentication the authenticated user
     * @return the order summary
     */
    @GetMapping("/{id}")
    @Operation(
            summary = "Get order details",
            description = "Retrieves order information including status, current location, and estimated time of arrival. " +
                          "Endusers can only access their own orders."
    )
    public ResponseEntity<OrderSummary> getOrder(
            @PathVariable("id") String orderId,
            Authentication authentication) {
        
        String userId = authentication.getName();
        
        log.info("Getting order: orderId={}, userId={}", orderId, userId);
        
        Order order = orderService.getOrderForRequester(userId, orderId, false);
        OrderSummary response = orderMapper.toSummary(order);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Cancels an order if it has not been picked up yet.
     * <p>
     * Can only cancel orders with status PENDING or ASSIGNED.
     * Cannot cancel once the order is IN_TRANSIT or in a terminal state.
     * </p>
     *
     * @param orderId the order ID to cancel
     * @param authentication the authenticated user
     * @return no content on successful cancellation
     */
    @DeleteMapping("/{id}")
    @Operation(
            summary = "Cancel an order",
            description = "Cancels an order that has not been picked up yet. " +
                          "Can only cancel orders with status PENDING or ASSIGNED. " +
                          "If the order is ASSIGNED, the drone is released back to IDLE."
    )
    public ResponseEntity<Void> cancelOrder(
            @PathVariable("id") String orderId,
            Authentication authentication) {
        
        String userId = authentication.getName();
        
        log.info("Cancelling order: orderId={}, userId={}", orderId, userId);
        
        orderService.cancelOrder(userId, orderId);
        
        return ResponseEntity.noContent().build();
    }
}
