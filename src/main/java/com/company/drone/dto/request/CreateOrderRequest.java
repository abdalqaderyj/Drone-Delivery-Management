package com.company.drone.dto.request;

import com.company.drone.model.embedded.LatLon;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for creating a new delivery order.
 * <p>
 * Endusers submit orders with an origin (pickup location) and destination
 * (delivery location). Both locations are validated for coordinate ranges.
 * </p>
 * <p>
 * Example:
 * <pre>
 * {
 *   "origin": {"lat": 24.7136, "lon": 46.6753},
 *   "destination": {"lat": 24.7743, "lon": 46.7386}
 * }
 * </pre>
 * </p>
 * <p>
 * Validation Rules:
 * <ul>
 *   <li>Both origin and destination are required</li>
 *   <li>Latitude must be between -90 and 90</li>
 *   <li>Longitude must be between -180 and 180</li>
 *   <li>Origin and destination must not be identical (checked at service layer)</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderRequest {

    /**
     * Pickup location for the order.
     * Coordinates must be valid latitude/longitude values.
     */
    @NotNull(message = "Origin is required")
    @Valid
    private LatLon origin;

    /**
     * Delivery destination for the order.
     * Coordinates must be valid latitude/longitude values.
     */
    @NotNull(message = "Destination is required")
    @Valid
    private LatLon destination;
}
