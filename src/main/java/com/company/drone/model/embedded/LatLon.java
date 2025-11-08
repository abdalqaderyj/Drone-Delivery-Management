package com.company.drone.model.embedded;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Embedded document representing geographic coordinates (latitude and longitude).
 * <p>
 * Used throughout the system to represent locations for orders (origin, destination, handoff),
 * drone positions, and tracking information.
 * </p>
 * <p>
 * Validation constraints ensure coordinates are within valid geographic ranges:
 * <ul>
 *   <li>Latitude: -90 to +90 degrees</li>
 *   <li>Longitude: -180 to +180 degrees</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LatLon {

    /**
     * Latitude coordinate in decimal degrees.
     * Valid range: -90 (South Pole) to +90 (North Pole).
     */
    @NotNull(message = "Latitude is required")
    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    private Double lat;

    /**
     * Longitude coordinate in decimal degrees.
     * Valid range: -180 (westernmost) to +180 (easternmost).
     */
    @NotNull(message = "Longitude is required")
    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    private Double lon;

    /**
     * Calculates the Haversine distance from this location to another location.
     * <p>
     * Uses the Haversine formula to compute the great-circle distance between
     * two points on a sphere given their longitudes and latitudes.
     * </p>
     *
     * @param other the destination location
     * @return distance in meters
     */
    public double distanceTo(LatLon other) {
        if (other == null) {
            throw new IllegalArgumentException("Destination location cannot be null");
        }

        final double earthRadiusMeters = 6371e3; // Earth radius in meters
        double lat1Rad = Math.toRadians(this.lat);
        double lat2Rad = Math.toRadians(other.lat);
        double deltaLatRad = Math.toRadians(other.lat - this.lat);
        double deltaLonRad = Math.toRadians(other.lon - this.lon);

        double a = Math.sin(deltaLatRad / 2) * Math.sin(deltaLatRad / 2) +
                   Math.cos(lat1Rad) * Math.cos(lat2Rad) *
                   Math.sin(deltaLonRad / 2) * Math.sin(deltaLonRad / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return earthRadiusMeters * c;
    }

    /**
     * Checks if this location is within a specified radius of another location.
     *
     * @param other the location to compare with
     * @param radiusMeters the radius threshold in meters
     * @return true if the distance is less than or equal to the radius, false otherwise
     */
    public boolean isWithinRadius(LatLon other, double radiusMeters) {
        return distanceTo(other) <= radiusMeters;
    }
}
