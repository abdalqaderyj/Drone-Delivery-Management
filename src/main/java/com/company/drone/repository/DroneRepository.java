package com.company.drone.repository;

import com.company.drone.model.entity.Drone;
import com.company.drone.model.enums.DroneStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * MongoDB repository interface for Drone entity operations.
 * <p>
 * Provides CRUD operations and custom query methods for drone management.
 * Supports atomic updates via service layer for maintaining consistency
 * during reservation and state transitions.
 * </p>
 * <p>
 * Key Operations:
 * <ul>
 *   <li>Finding drones by name (for authentication and identification)</li>
 *   <li>Finding drones by status (for operational monitoring)</li>
 *   <li>Atomic updates for currentOrderId (via MongoTemplate in service layer)</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Repository
public interface DroneRepository extends MongoRepository<Drone, String> {

    /**
     * Finds a drone by its unique name.
     * <p>
     * Leverages the unique index on the name field for efficient lookup.
     * Used for drone authentication and identification in API calls.
     * </p>
     *
     * @param name the unique name of the drone
     * @return an Optional containing the drone if found, empty otherwise
     */
    Optional<Drone> findByName(String name);

    /**
     * Finds all drones with a specific operational status.
     * <p>
     * Useful for operational dashboards and monitoring:
     * <ul>
     *   <li>Finding all IDLE drones (available capacity)</li>
     *   <li>Finding all DELIVERING drones (active operations)</li>
     *   <li>Finding all BROKEN drones (maintenance queue)</li>
     * </ul>
     * </p>
     *
     * @param status the operational status to filter by
     * @return list of drones with the specified status
     */
    List<Drone> findByStatus(DroneStatus status);

    /**
     * Checks if a drone exists with the given name.
     * <p>
     * Useful for validation before creating new drones to prevent duplicates.
     * </p>
     *
     * @param name the drone name to check
     * @return true if a drone exists with the given name, false otherwise
     */
    boolean existsByName(String name);
}
