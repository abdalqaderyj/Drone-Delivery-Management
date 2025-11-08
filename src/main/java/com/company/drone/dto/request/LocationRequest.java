package com.company.drone.dto.request;

import com.company.drone.model.embedded.LatLon;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for drone location updates.
 * <p>
 * Used in:
 * <ul>
 *   <li>POST /drones/{id}/pickup - validates drone is at pickup location</li>
 *   <li>POST /drones/{id}/heartbeat - updates drone location and order tracking</li>
 * </ul>
 * </p>
 * <p>
 * Example:
 * <pre>
 * {
 *   "latitude": 24.7136,
 *   "longitude": 46.6753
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
public class LocationRequest {

    /**
     * Current latitude of the drone in decimal degrees.
     * Valid range: -90 (South Pole) to +90 (North Pole).
     */
    @NotNull(message = "Latitude is required")
    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    private Double latitude;

    /**
     * Current longitude of the drone in decimal degrees.
     * Valid range: -180 (westernmost) to +180 (easternmost).
     */
    @NotNull(message = "Longitude is required")
    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    private Double longitude;

    /**
     * Converts this LocationRequest to a LatLon embedded object.
     *
     * @return LatLon object with lat and lon from this request
     */
    public LatLon toLatLon() {
        return new LatLon(this.latitude, this.longitude);
    }
}
