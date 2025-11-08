package com.company.drone.repository;

import com.company.drone.model.entity.Order;
import com.company.drone.model.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * MongoDB repository interface for Order entity operations.
 * <p>
 * Provides CRUD operations and custom query methods for order management.
 * Complex atomic operations (reservation via findOneAndUpdate) are implemented
 * in the service layer using MongoTemplate for precise control over concurrent access.
 * </p>
 * <p>
 * Key Operations:
 * <ul>
 *   <li>Finding orders by user (ownership validation)</li>
 *   <li>Finding orders by status (operational queries, admin views)</li>
 *   <li>Finding orders by assigned drone (drone's current job lookup)</li>
 *   <li>Atomic reservation (via MongoTemplate in service layer with FIFO ordering)</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Repository
public interface OrderRepository extends MongoRepository<Order, String> {

    /**
     * Finds all orders created by a specific user with pagination support.
     * <p>
     * Used for enduser views of their order history.
     * Leverages the compound index on {createdByUserId, createdAt} for efficient retrieval.
     * </p>
     *
     * @param createdByUserId the ID of the user who created the orders
     * @param pageable pagination and sorting parameters
     * @return a page of orders created by the specified user
     */
    Page<Order> findByCreatedByUserId(String createdByUserId, Pageable pageable);

    /**
     * Finds all orders with a specific status with pagination support.
     * <p>
     * Used by admins to filter orders by lifecycle state.
     * Leverages the compound index on {status, createdAt} for efficient retrieval.
     * </p>
     *
     * @param status the order status to filter by
     * @param pageable pagination and sorting parameters
     * @return a page of orders with the specified status
     */
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    /**
     * Finds an order currently assigned to a specific drone.
     * <p>
     * Used for drone operations to retrieve their current job details.
     * A drone should have at most one assigned order at any time.
     * </p>
     *
     * @param assignedDroneId the ID of the drone
     * @return an Optional containing the order if one is assigned to the drone, empty otherwise
     */
    Optional<Order> findByAssignedDroneId(String assignedDroneId);

    /**
     * Finds an order by ID and creator user ID.
     * <p>
     * Used for ownership validation when endusers access their orders.
     * Ensures a user can only retrieve orders they created.
     * </p>
     *
     * @param id the order ID
     * @param createdByUserId the ID of the user who created the order
     * @return an Optional containing the order if found and owned by the user, empty otherwise
     */
    Optional<Order> findByIdAndCreatedByUserId(String id, String createdByUserId);

    /**
     * Finds all orders (for admin pagination).
     * <p>
     * Inherited from MongoRepository but explicitly documented for clarity.
     * Used by admin endpoints to retrieve all orders with pagination and sorting.
     * </p>
     *
     * @param pageable pagination and sorting parameters
     * @return a page of all orders
     */
    @Override
    Page<Order> findAll(Pageable pageable);
}
