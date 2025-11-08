package com.company.drone.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for drone heartbeat endpoint.
 * <p>
 * Returns the current drone status along with the current order information
 * if the drone has an assigned order.
 * </p>
 * <p>
 * This allows drones to update their location and simultaneously receive
 * their current status and order details in a single request.
 * </p>
 * <p>
 * Example response when drone has an order:
 * <pre>
 * {
 *   "drone": {
 *     "id": "507f191e810c19729de860ea",
 *     "name": "drone-001",
 *     "status": "DELIVERING",
 *     "latitude": 24.7440,
 *     "longitude": 46.7070,
 *     "currentOrderId": "507f1f77bcf86cd799439011",
 *     "lastHeartbeatAt": "2025-11-07T19:37:00Z"
 *   },
 *   "order": {
 *     "id": "507f1f77bcf86cd799439011",
 *     "status": "IN_TRANSIT",
 *     "destination": { "lat": 24.7743, "lon": 46.7386 },
 *     "eta": "2025-11-07T19:45:00Z"
 *   }
 * }
 * </pre>
 * </p>
 * <p>
 * When drone has no assigned order (IDLE or BROKEN without order):
 * <pre>
 * {
 *   "drone": {
 *     "id": "507f191e810c19729de860ea",
 *     "name": "drone-001",
 *     "status": "IDLE",
 *     "latitude": 24.7440,
 *     "longitude": 46.7070,
 *     "lastHeartbeatAt": "2025-11-07T19:37:00Z"
 *   }
 * }
 * </pre>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HeartbeatResponse {

    /**
     * Current drone status and information after heartbeat update.
     * Always present in the response.
     */
    private DroneSummary drone;

    /**
     * Current order information if the drone has an assigned order.
     * Null when the drone is IDLE or BROKEN without an active order.
     */
    private OrderSummary order;
}
