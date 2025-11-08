package com.company.drone.dto.request;

import com.company.drone.model.embedded.LatLon;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for updating an existing order (admin only).
 * <p>
 * Admins can update the origin and/or destination of an order.
 * Both fields are optional; at least one must be provided.
 * Updates are only allowed when the order is in PENDING or ASSIGNED state.
 * </p>
 * <p>
 * Example:
 * <pre>
 * {
 *   "origin": {"lat": 24.7200, "lon": 46.6800},
 *   "destination": {"lat": 24.7800, "lon": 46.7400}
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
public class UpdateOrderRequest {

    /**
     * Optional new pickup location for the order.
     * If provided, must contain valid latitude/longitude values.
     */
    @Valid
    private LatLon origin;

    /**
     * Optional new delivery destination for the order.
     * If provided, must contain valid latitude/longitude values.
     */
    @Valid
    private LatLon destination;
}
