package com.company.drone.service.impl;

import com.company.drone.exception.ConflictException;
import com.company.drone.exception.ForbiddenException;
import com.company.drone.exception.NotFoundException;
import com.company.drone.exception.ValidationException;
import com.company.drone.model.embedded.LatLon;
import com.company.drone.model.entity.Drone;
import com.company.drone.model.entity.Order;
import com.company.drone.model.enums.DroneStatus;
import com.company.drone.model.enums.OrderStatus;
import com.company.drone.repository.DroneRepository;
import com.company.drone.repository.OrderRepository;
import com.company.drone.service.util.LocationUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link OrderServiceImpl}.
 * <p>
 * Uses Mockito to mock repository and utility dependencies.
 * Tests follow the naming convention: methodName_behavior_expectedResult
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private DroneRepository droneRepository;

    @Mock
    private LocationUtils locationUtils;

    @InjectMocks
    private OrderServiceImpl orderService;

    private static final String USER_ID = "user123";
    private static final String ORDER_ID = "order123";
    private static final String DRONE_ID = "drone123";
    private LatLon origin;
    private LatLon destination;
    private Order testOrder;

    @BeforeEach
    void setUp() {
        origin = new LatLon(24.7136, 46.6753);
        destination = new LatLon(24.7743, 46.7386);
        
        testOrder = Order.builder()
                .id(ORDER_ID)
                .createdByUserId(USER_ID)
                .status(OrderStatus.PENDING)
                .origin(origin)
                .destination(destination)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    // ========== createOrder tests ==========

    @Test
    void createOrder_validInput_createsOrderSuccessfully() {
        // Arrange
        when(locationUtils.calculateDistance(origin, destination)).thenReturn(7500.0);
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        // Act
        Order result = orderService.createOrder(USER_ID, origin, destination);

        // Assert
        assertNotNull(result);
        assertEquals(USER_ID, result.getCreatedByUserId());
        assertEquals(OrderStatus.PENDING, result.getStatus());
        assertEquals(origin, result.getOrigin());
        assertEquals(destination, result.getDestination());
        verify(locationUtils).calculateDistance(origin, destination);
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void createOrder_nullUserId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.createOrder(null, origin, destination)
        );

        assertEquals("User ID cannot be null or empty", exception.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrder_emptyUserId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.createOrder("", origin, destination)
        );

        assertEquals("User ID cannot be null or empty", exception.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrder_nullOrigin_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.createOrder(USER_ID, null, destination)
        );

        assertEquals("Origin cannot be null", exception.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrder_nullDestination_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.createOrder(USER_ID, origin, null)
        );

        assertEquals("Destination cannot be null", exception.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrder_identicalLocations_throwsValidationException() {
        // Arrange
        when(locationUtils.calculateDistance(origin, origin)).thenReturn(0.0);

        // Act & Assert
        ValidationException exception = assertThrows(
                ValidationException.class,
                () -> orderService.createOrder(USER_ID, origin, origin)
        );

        assertEquals("ORIGIN_EQUALS_DEST", exception.getCode());
        assertEquals("Origin and destination cannot be identical", exception.getMessage());
        verify(locationUtils).calculateDistance(origin, origin);
        verify(orderRepository, never()).save(any());
    }

    // ========== cancelOrder tests ==========

    @Test
    void cancelOrder_pendingOrder_cancelsSuccessfully() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        // Act
        orderService.cancelOrder(USER_ID, ORDER_ID);

        // Assert
        verify(orderRepository).findById(ORDER_ID);
        verify(orderRepository).save(argThat(order ->
                order.getStatus() == OrderStatus.CANCELLED &&
                order.getAssignedDroneId() == null
        ));
    }

    @Test
    void cancelOrder_assignedOrderWithDrone_releasesDroneAndCancels() {
        // Arrange
        testOrder.setStatus(OrderStatus.ASSIGNED);
        testOrder.setAssignedDroneId(DRONE_ID);

        Drone drone = Drone.builder()
                .id(DRONE_ID)
                .status(DroneStatus.DELIVERING)
                .currentOrderId(ORDER_ID)
                .build();

        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(drone));
        when(droneRepository.save(any(Drone.class))).thenReturn(drone);
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        // Act
        orderService.cancelOrder(USER_ID, ORDER_ID);

        // Assert
        verify(droneRepository).findById(DRONE_ID);
        verify(droneRepository).save(argThat(d ->
                d.getStatus() == DroneStatus.IDLE &&
                d.getCurrentOrderId() == null
        ));
        verify(orderRepository).save(argThat(order ->
                order.getStatus() == OrderStatus.CANCELLED
        ));
    }

    @Test
    void cancelOrder_nonExistentOrder_throwsNotFoundException() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> orderService.cancelOrder(USER_ID, ORDER_ID)
        );

        assertEquals("ORDER_NOT_FOUND", exception.getCode());
        assertTrue(exception.getMessage().contains("Order not found"));
        verify(orderRepository).findById(ORDER_ID);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancelOrder_notOwner_throwsForbiddenException() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act & Assert
        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> orderService.cancelOrder("differentUser", ORDER_ID)
        );

        assertEquals("FORBIDDEN", exception.getCode());
        assertTrue(exception.getMessage().contains("your own orders"));
        verify(orderRepository).findById(ORDER_ID);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancelOrder_inTransitOrder_throwsConflictException() {
        // Arrange
        testOrder.setStatus(OrderStatus.IN_TRANSIT);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> orderService.cancelOrder(USER_ID, ORDER_ID)
        );

        assertEquals("INVALID_STATE", exception.getCode());
        assertTrue(exception.getMessage().contains("cannot be cancelled"));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancelOrder_deliveredOrder_throwsConflictException() {
        // Arrange
        testOrder.setStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> orderService.cancelOrder(USER_ID, ORDER_ID)
        );

        assertEquals("INVALID_STATE", exception.getCode());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancelOrder_nullUserId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.cancelOrder(null, ORDER_ID)
        );

        assertEquals("User ID cannot be null or empty", exception.getMessage());
        verify(orderRepository, never()).findById(anyString());
    }

    @Test
    void cancelOrder_nullOrderId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.cancelOrder(USER_ID, null)
        );

        assertEquals("Order ID cannot be null or empty", exception.getMessage());
        verify(orderRepository, never()).findById(anyString());
    }

    // ========== getOrderForRequester tests ==========

    @Test
    void getOrderForRequester_ownerAccess_returnsOrder() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act
        Order result = orderService.getOrderForRequester(USER_ID, ORDER_ID, false);

        // Assert
        assertNotNull(result);
        assertEquals(ORDER_ID, result.getId());
        assertEquals(USER_ID, result.getCreatedByUserId());
        verify(orderRepository).findById(ORDER_ID);
    }

    @Test
    void getOrderForRequester_adminAccess_returnsOrderRegardlessOfOwner() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act
        Order result = orderService.getOrderForRequester("adminUser", ORDER_ID, true);

        // Assert
        assertNotNull(result);
        assertEquals(ORDER_ID, result.getId());
        verify(orderRepository).findById(ORDER_ID);
    }

    @Test
    void getOrderForRequester_nonOwnerNonAdmin_throwsNotFoundException() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> orderService.getOrderForRequester("otherUser", ORDER_ID, false)
        );

        assertEquals("ORDER_NOT_FOUND", exception.getCode());
        verify(orderRepository).findById(ORDER_ID);
    }

    @Test
    void getOrderForRequester_nonExistentOrder_throwsNotFoundException() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> orderService.getOrderForRequester(USER_ID, ORDER_ID, false)
        );

        assertEquals("ORDER_NOT_FOUND", exception.getCode());
        verify(orderRepository).findById(ORDER_ID);
    }

    @Test
    void getOrderForRequester_nullUserId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.getOrderForRequester(null, ORDER_ID, false)
        );

        assertEquals("User ID cannot be null or empty", exception.getMessage());
        verify(orderRepository, never()).findById(anyString());
    }

    @Test
    void getOrderForRequester_nullOrderId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.getOrderForRequester(USER_ID, null, false)
        );

        assertEquals("Order ID cannot be null or empty", exception.getMessage());
        verify(orderRepository, never()).findById(anyString());
    }

    // ========== adminListOrders tests ==========

    @Test
    void adminListOrders_noStatusFilter_returnsAllOrders() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<Order> expectedPage = new PageImpl<>(Arrays.asList(testOrder));
        when(orderRepository.findAll(pageable)).thenReturn(expectedPage);

        // Act
        Page<Order> result = orderService.adminListOrders(null, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(orderRepository).findAll(pageable);
        verify(orderRepository, never()).findByStatus(any(), any());
    }

    @Test
    void adminListOrders_emptyStatusFilter_returnsAllOrders() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<Order> expectedPage = new PageImpl<>(Arrays.asList(testOrder));
        when(orderRepository.findAll(pageable)).thenReturn(expectedPage);

        // Act
        Page<Order> result = orderService.adminListOrders("", pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(orderRepository).findAll(pageable);
    }

    @Test
    void adminListOrders_validStatusFilter_returnsFilteredOrders() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<Order> expectedPage = new PageImpl<>(Arrays.asList(testOrder));
        when(orderRepository.findByStatus(OrderStatus.PENDING, pageable)).thenReturn(expectedPage);

        // Act
        Page<Order> result = orderService.adminListOrders("PENDING", pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(orderRepository).findByStatus(OrderStatus.PENDING, pageable);
        verify(orderRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void adminListOrders_invalidStatus_throwsValidationException() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act & Assert
        ValidationException exception = assertThrows(
                ValidationException.class,
                () -> orderService.adminListOrders("INVALID_STATUS", pageable)
        );

        assertEquals("INVALID_STATUS", exception.getCode());
        assertTrue(exception.getMessage().contains("Invalid status"));
    }

    // ========== adminUpdateOrder tests ==========

    @Test
    void adminUpdateOrder_updateOrigin_updatesSuccessfully() {
        // Arrange
        LatLon newOrigin = new LatLon(25.0, 47.0);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(locationUtils.calculateDistance(newOrigin, destination)).thenReturn(8000.0);
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        // Act
        Order result = orderService.adminUpdateOrder(ORDER_ID, newOrigin, null);

        // Assert
        assertNotNull(result);
        verify(orderRepository).findById(ORDER_ID);
        verify(locationUtils).calculateDistance(newOrigin, destination);
        verify(orderRepository).save(argThat(order ->
                order.getOrigin().equals(newOrigin)
        ));
    }

    @Test
    void adminUpdateOrder_updateDestination_updatesSuccessfully() {
        // Arrange
        LatLon newDestination = new LatLon(25.5, 47.5);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(locationUtils.calculateDistance(origin, newDestination)).thenReturn(9000.0);
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        // Act
        Order result = orderService.adminUpdateOrder(ORDER_ID, null, newDestination);

        // Assert
        assertNotNull(result);
        verify(orderRepository).findById(ORDER_ID);
        verify(locationUtils).calculateDistance(origin, newDestination);
        verify(orderRepository).save(argThat(order ->
                order.getDestination().equals(newDestination)
        ));
    }

    @Test
    void adminUpdateOrder_updateBoth_updatesSuccessfully() {
        // Arrange
        LatLon newOrigin = new LatLon(25.0, 47.0);
        LatLon newDestination = new LatLon(25.5, 47.5);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(locationUtils.calculateDistance(newOrigin, newDestination)).thenReturn(8500.0);
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        // Act
        Order result = orderService.adminUpdateOrder(ORDER_ID, newOrigin, newDestination);

        // Assert
        assertNotNull(result);
        verify(orderRepository).save(argThat(order ->
                order.getOrigin().equals(newOrigin) &&
                order.getDestination().equals(newDestination)
        ));
    }

    @Test
    void adminUpdateOrder_assignedOrder_updatesSuccessfully() {
        // Arrange
        testOrder.setStatus(OrderStatus.ASSIGNED);
        LatLon newOrigin = new LatLon(25.0, 47.0);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(locationUtils.calculateDistance(newOrigin, destination)).thenReturn(8000.0);
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        // Act
        Order result = orderService.adminUpdateOrder(ORDER_ID, newOrigin, null);

        // Assert
        assertNotNull(result);
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void adminUpdateOrder_inTransitOrder_throwsConflictException() {
        // Arrange
        testOrder.setStatus(OrderStatus.IN_TRANSIT);
        LatLon newOrigin = new LatLon(25.0, 47.0);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> orderService.adminUpdateOrder(ORDER_ID, newOrigin, null)
        );

        assertEquals("INVALID_STATE", exception.getCode());
        assertTrue(exception.getMessage().contains("Cannot update order"));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void adminUpdateOrder_deliveredOrder_throwsConflictException() {
        // Arrange
        testOrder.setStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> orderService.adminUpdateOrder(ORDER_ID, origin, destination)
        );

        assertEquals("INVALID_STATE", exception.getCode());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void adminUpdateOrder_identicalLocations_throwsValidationException() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(locationUtils.calculateDistance(origin, origin)).thenReturn(0.0);

        // Act & Assert
        ValidationException exception = assertThrows(
                ValidationException.class,
                () -> orderService.adminUpdateOrder(ORDER_ID, origin, origin)
        );

        assertEquals("ORIGIN_EQUALS_DEST", exception.getCode());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void adminUpdateOrder_nonExistentOrder_throwsNotFoundException() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> orderService.adminUpdateOrder(ORDER_ID, origin, null)
        );

        assertEquals("ORDER_NOT_FOUND", exception.getCode());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void adminUpdateOrder_nullOrderId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.adminUpdateOrder(null, origin, destination)
        );

        assertEquals("Order ID cannot be null or empty", exception.getMessage());
        verify(orderRepository, never()).findById(anyString());
    }

    @Test
    void adminUpdateOrder_bothLocationsNull_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.adminUpdateOrder(ORDER_ID, null, null)
        );

        assertEquals("At least one of origin or destination must be provided", exception.getMessage());
        verify(orderRepository, never()).findById(anyString());
    }

    // ========== findById tests ==========

    @Test
    void findById_existingOrder_returnsOrder() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act
        Optional<Order> result = orderService.findById(ORDER_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(ORDER_ID, result.get().getId());
        verify(orderRepository).findById(ORDER_ID);
    }

    @Test
    void findById_nonExistentOrder_returnsEmpty() {
        // Arrange
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        // Act
        Optional<Order> result = orderService.findById(ORDER_ID);

        // Assert
        assertFalse(result.isPresent());
        verify(orderRepository).findById(ORDER_ID);
    }
}
