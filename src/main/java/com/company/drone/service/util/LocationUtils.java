package com.company.drone.service.util;

import com.company.drone.model.embedded.LatLon;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Utility class for location-based calculations including distance and ETA.
 * <p>
 * Provides methods for:
 * <ul>
 *   <li>Calculating great-circle distance using Haversine formula</li>
 *   <li>Estimating arrival time based on distance and average speed</li>
 *   <li>Validating proximity for pickup operations</li>
 * </ul>
 * </p>
 * <p>
 * Configuration:
 * <ul>
 *   <li>{@code app.drone.avg-speed-mps}: Average drone speed in meters/second (default: 10 m/s ≈ 36 km/h)</li>
 *   <li>{@code app.drone.pickup-radius-meters}: Allowed pickup radius in meters (default: 100m)</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Component
public class LocationUtils {

    /** Earth's mean radius in meters for Haversine calculations. */
    private static final double EARTH_RADIUS_METERS = 6371e3;

    /** Average drone speed in meters per second. */
    private final double averageSpeedMps;

    /** Allowed radius for pickup validation in meters. */
    private final double pickupRadiusMeters;

    /**
     * Constructs LocationUtils with configurable speed and radius parameters.
     *
     * @param averageSpeedMps average drone speed in meters/second (default: 10)
     * @param pickupRadiusMeters allowed pickup radius in meters (default: 100)
     */
    public LocationUtils(
            @Value("${app.drone.avg-speed-mps:10}") double averageSpeedMps,
            @Value("${app.drone.pickup-radius-meters:100}") double pickupRadiusMeters) {
        this.averageSpeedMps = averageSpeedMps;
        this.pickupRadiusMeters = pickupRadiusMeters;
    }

    /**
     * Calculates the great-circle distance between two points using the Haversine formula.
     * <p>
     * The Haversine formula determines the shortest distance over the earth's surface,
     * giving an 'as-the-crow-flies' distance between the points (ignoring any hills, valleys, etc.).
     * </p>
     * <p>
     * Formula:
     * <pre>
     * a = sin²(Δφ/2) + cos φ1 ⋅ cos φ2 ⋅ sin²(Δλ/2)
     * c = 2 ⋅ atan2(√a, √(1−a))
     * d = R ⋅ c
     * </pre>
     * where φ is latitude, λ is longitude, R is earth's radius (6371 km)
     * </p>
     *
     * @param from starting location
     * @param to destination location
     * @return distance in meters
     * @throws IllegalArgumentException if either location is null
     */
    public double calculateDistance(LatLon from, LatLon to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Both locations must be non-null");
        }

        double φ1 = Math.toRadians(from.getLat());
        double φ2 = Math.toRadians(to.getLat());
        double Δφ = Math.toRadians(to.getLat() - from.getLat());
        double Δλ = Math.toRadians(to.getLon() - from.getLon());

        double a = Math.sin(Δφ / 2) * Math.sin(Δφ / 2) +
                   Math.cos(φ1) * Math.cos(φ2) *
                   Math.sin(Δλ / 2) * Math.sin(Δλ / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_METERS * c;
    }

    /**
     * Calculates estimated time of arrival based on current location and destination.
     * <p>
     * Uses a simple heuristic: straight-line distance divided by average speed.
     * Does not account for obstacles, air traffic, or weather conditions.
     * </p>
     *
     * @param currentLocation current position
     * @param destination target location
     * @return estimated arrival time (Instant)
     * @throws IllegalArgumentException if either location is null
     */
    public Instant calculateEta(LatLon currentLocation, LatLon destination) {
        double distanceMeters = calculateDistance(currentLocation, destination);
        long travelTimeSeconds = (long) (distanceMeters / averageSpeedMps);
        return Instant.now().plus(Duration.ofSeconds(travelTimeSeconds));
    }

    /**
     * Validates if a drone is within the allowed pickup radius of a location.
     * <p>
     * Used to enforce proximity requirements before allowing pickup operations.
     * The radius threshold is configurable via {@code app.drone.pickup-radius-meters}.
     * </p>
     *
     * @param droneLocation current drone position
     * @param pickupLocation required pickup location
     * @return true if within radius, false otherwise
     * @throws IllegalArgumentException if either location is null
     */
    public boolean isWithinPickupRadius(LatLon droneLocation, LatLon pickupLocation) {
        double distance = calculateDistance(droneLocation, pickupLocation);
        return distance <= pickupRadiusMeters;
    }

    /**
     * Gets the configured pickup radius in meters.
     *
     * @return pickup radius in meters
     */
    public double getPickupRadiusMeters() {
        return pickupRadiusMeters;
    }

    /**
     * Gets the configured average speed in meters per second.
     *
     * @return average speed in m/s
     */
    public double getAverageSpeedMps() {
        return averageSpeedMps;
    }
}
