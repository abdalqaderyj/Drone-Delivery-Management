package com.company.drone.mapper;

import com.company.drone.dto.response.OrderSummary;
import com.company.drone.model.entity.Order;
import org.springframework.stereotype.Component;

/**
 * Mapper for converting Order entities to OrderSummary DTOs.
 * <p>
 * Provides clean separation between domain entities and API response objects,
 * following the Data Transfer Object pattern and SOLID principles.
 * </p>
 * <p>
 * This mapper handles:
 * <ul>
 *   <li>Converting ObjectId to String for API responses</li>
 *   <li>Mapping all order fields including optional handoffLocation</li>
 *   <li>Preserving embedded LatLon objects</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Component
public class OrderMapper {

    /**
     * Converts an Order entity to an OrderSummary DTO.
     * <p>
     * Maps all fields from the entity to the DTO, converting ObjectId
     * references to String representations for API responses.
     * </p>
     *
     * @param order the order entity to convert
     * @return OrderSummary DTO for API response
     * @throws IllegalArgumentException if order is null
     */
    public OrderSummary toSummary(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null");
        }

        return OrderSummary.builder()
                .id(order.getId())
                .status(order.getStatus() != null ? order.getStatus().name() : null)
                .origin(order.getOrigin())
                .destination(order.getDestination())
                .handoffLocation(order.getHandoffLocation())
                .assignedDroneId(order.getAssignedDroneId())
                .lastKnownLocation(order.getLastKnownLocation())
                .eta(order.getEta())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
