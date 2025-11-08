package com.company.drone.mapper;

import com.company.drone.dto.response.DroneSummary;
import com.company.drone.model.entity.Drone;
import org.springframework.stereotype.Component;

/**
 * Mapper for converting Drone entities to DroneSummary DTOs.
 * <p>
 * Provides clean separation between domain entities and API response objects,
 * following the Data Transfer Object pattern and SOLID principles.
 * </p>
 * <p>
 * This mapper handles:
 * <ul>
 *   <li>Converting all drone fields including status and location</li>
 *   <li>Mapping optional currentOrderId</li>
 *   <li>Preserving timestamps for tracking and monitoring</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Component
public class DroneMapper {

    /**
     * Converts a Drone entity to a DroneSummary DTO.
     * <p>
     * Maps all fields from the entity to the DTO for API responses,
     * maintaining consistency across all drone-related endpoints.
     * </p>
     *
     * @param drone the drone entity to convert
     * @return DroneSummary DTO for API response
     * @throws IllegalArgumentException if drone is null
     */
    public DroneSummary toSummary(Drone drone) {
        if (drone == null) {
            throw new IllegalArgumentException("Drone cannot be null");
        }

        return DroneSummary.builder()
                .id(drone.getId())
                .name(drone.getName())
                .status(drone.getStatus() != null ? drone.getStatus().name() : null)
                .latitude(drone.getLatitude())
                .longitude(drone.getLongitude())
                .currentOrderId(drone.getCurrentOrderId())
                .lastHeartbeatAt(drone.getLastHeartbeatAt())
                .createdAt(drone.getCreatedAt())
                .updatedAt(drone.getUpdatedAt())
                .build();
    }
}
