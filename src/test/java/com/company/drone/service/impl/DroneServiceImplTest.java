package com.company.drone.service.impl;

import com.company.drone.dto.response.HeartbeatResponse;
import com.company.drone.exception.ConflictException;
import com.company.drone.exception.NotFoundException;
import com.company.drone.exception.ValidationException;
import com.company.drone.mapper.DroneMapper;
import com.company.drone.mapper.OrderMapper;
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
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link DroneServiceImpl}.
 * <p>
 * Uses Mockito to mock repository, MongoDB template, and utility dependencies.
 * Tests follow the naming convention: methodName_behavior_expectedResult
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class DroneServiceImplTest {

    @Mock
    private DroneRepository droneRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private LocationUtils locationUtils;

    @Mock
    private DroneMapper droneMapper;

    @Mock
    private OrderMapper orderMapper;

    @InjectMocks
    private DroneServiceImpl droneService;

    private static final String DRONE_ID = "drone123";
    private static final String ORDER_ID = "order123";
    private Drone testDrone;
    private Order testOrder;
    private LatLon droneLocation;
    private LatLon origin;
    private LatLon destination;

    @BeforeEach
    void setUp() {
        droneLocation = new LatLon(24.7136, 46.6753);
        origin = new LatLon(24.7136, 46.6753);
        destination = new LatLon(24.7743, 46.7386);

        testDrone = Drone.builder()
                .id(DRONE_ID)
                .name("drone-001")
                .status(DroneStatus.IDLE)
                .latitude(24.7136)
                .longitude(46.6753)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        testOrder = Order.builder()
                .id(ORDER_ID)
                .createdByUserId("user123")
                .status(OrderStatus.PENDING)
                .origin(origin)
                .destination(destination)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    // ========== reserve tests ==========

    @Test
    void reserve_idleDroneWithPendingOrder_reservesSuccessfully() {
        // Arrange
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        // First call for order, second call for drone update
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), eq(Order.class)))
                .thenReturn(testOrder);
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), eq(Drone.class)))
                .thenReturn(testDrone);

        // Act
        Optional<Order> result = droneService.reserve(DRONE_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(ORDER_ID, result.get().getId());
        verify(droneRepository).findById(DRONE_ID);
        verify(mongoTemplate).findAndModify(any(Query.class), any(Update.class), eq(Order.class));
        verify(mongoTemplate).findAndModify(any(Query.class), any(Update.class), eq(Drone.class));
    }

    @Test
    void reserve_noPendingOrders_returnsEmpty() {
        // Arrange
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), eq(Order.class)))
                .thenReturn(null);

        // Act
        Optional<Order> result = droneService.reserve(DRONE_ID);

        // Assert
        assertFalse(result.isPresent());
        verify(droneRepository).findById(DRONE_ID);
        verify(mongoTemplate).findAndModify(any(Query.class), any(Update.class), eq(Order.class));
        verify(droneRepository, never()).save(any());
    }

    @Test
    void reserve_droneNotFound_throwsNotFoundException() {
        // Arrange
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.empty());

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> droneService.reserve(DRONE_ID)
        );

        assertEquals("DRONE_NOT_FOUND", exception.getCode());
        verify(droneRepository).findById(DRONE_ID);
        verify(mongoTemplate, never()).findAndModify(any(), any(), any());
    }

    @Test
    void reserve_droneNotIdle_throwsConflictException() {
        // Arrange
        testDrone.setStatus(DroneStatus.DELIVERING);
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> droneService.reserve(DRONE_ID)
        );

        assertEquals("DRONE_NOT_IDLE", exception.getCode());
        verify(mongoTemplate, never()).findAndModify(any(), any(), any());
    }

    @Test
    void reserve_droneAlreadyHasOrder_throwsConflictException() {
        // Arrange
        testDrone.setCurrentOrderId("existingOrder");
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> droneService.reserve(DRONE_ID)
        );

        assertEquals("DRONE_HAS_ORDER", exception.getCode());
        verify(mongoTemplate, never()).findAndModify(any(), any(), any());
    }

    @Test
    void reserve_nullDroneId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> droneService.reserve(null)
        );

        assertEquals("Drone ID cannot be null or empty", exception.getMessage());
        verify(droneRepository, never()).findById(anyString());
    }

    @Test
    void reserve_emptyDroneId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> droneService.reserve("")
        );

        assertEquals("Drone ID cannot be null or empty", exception.getMessage());
        verify(droneRepository, never()).findById(anyString());
    }

    // ========== pickup tests ==========

    @Test
    void pickup_validLocationWithinRadius_picksUpSuccessfully() {
        // Arrange
        testDrone.setStatus(DroneStatus.DELIVERING);
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.ASSIGNED);
        testOrder.setAssignedDroneId(DRONE_ID);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(locationUtils.isWithinPickupRadius(droneLocation, origin)).thenReturn(true);
        when(locationUtils.calculateEta(droneLocation, destination)).thenReturn(Instant.now().plusSeconds(600));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        // Act
        Order result = droneService.pickup(DRONE_ID, droneLocation);

        // Assert
        assertNotNull(result);
        verify(droneRepository).findById(DRONE_ID);
        verify(orderRepository).findById(ORDER_ID);
        verify(locationUtils).isWithinPickupRadius(droneLocation, origin);
        verify(orderRepository).save(argThat(order ->
                order.getStatus() == OrderStatus.IN_TRANSIT &&
                order.getLastKnownLocation() != null
        ));
    }

    @Test
    void pickup_locationTooFar_throwsValidationException() {
        // Arrange
        testDrone.setStatus(DroneStatus.DELIVERING);
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.ASSIGNED);
        testOrder.setAssignedDroneId(DRONE_ID);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(locationUtils.isWithinPickupRadius(droneLocation, origin)).thenReturn(false);
        when(locationUtils.calculateDistance(droneLocation, origin)).thenReturn(500.0);
        when(locationUtils.getPickupRadiusMeters()).thenReturn(100.0);

        // Act & Assert
        ValidationException exception = assertThrows(
                ValidationException.class,
                () -> droneService.pickup(DRONE_ID, droneLocation)
        );

        assertEquals("PICKUP_TOO_FAR", exception.getCode());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void pickup_handoffLocation_usesHandoffLocationForValidation() {
        // Arrange
        LatLon handoffLocation = new LatLon(25.0, 47.0);
        testDrone.setStatus(DroneStatus.DELIVERING);
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.ASSIGNED);
        testOrder.setAssignedDroneId(DRONE_ID);
        testOrder.setHandoffLocation(handoffLocation);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(locationUtils.isWithinPickupRadius(droneLocation, handoffLocation)).thenReturn(true);
        when(locationUtils.calculateEta(droneLocation, destination)).thenReturn(Instant.now().plusSeconds(600));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        // Act
        Order result = droneService.pickup(DRONE_ID, droneLocation);

        // Assert
        assertNotNull(result);
        verify(locationUtils).isWithinPickupRadius(droneLocation, handoffLocation);
    }

    @Test
    void pickup_noAssignedOrder_throwsConflictException() {
        // Arrange
        testDrone.setCurrentOrderId(null);
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> droneService.pickup(DRONE_ID, droneLocation)
        );

        assertEquals("NO_ASSIGNED_ORDER", exception.getCode());
        verify(orderRepository, never()).findById(anyString());
    }

    @Test
    void pickup_orderNotAssigned_throwsConflictException() {
        // Arrange
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.PENDING);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> droneService.pickup(DRONE_ID, droneLocation)
        );

        assertEquals("INVALID_STATE", exception.getCode());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void pickup_nullDroneId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> droneService.pickup(null, droneLocation)
        );

        assertEquals("Drone ID cannot be null or empty", exception.getMessage());
    }

    @Test
    void pickup_nullLocation_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> droneService.pickup(DRONE_ID, null)
        );

        assertEquals("Drone location cannot be null", exception.getMessage());
    }

    // ========== delivered tests ==========

    @Test
    void delivered_inTransitOrder_marksAsDeliveredSuccessfully() {
        // Arrange
        testDrone.setStatus(DroneStatus.DELIVERING);
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.IN_TRANSIT);
        testOrder.setAssignedDroneId(DRONE_ID);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);
        when(droneRepository.save(any(Drone.class))).thenReturn(testDrone);

        // Act
        Order result = droneService.delivered(DRONE_ID);

        // Assert
        assertNotNull(result);
        verify(orderRepository).save(argThat(order ->
                order.getStatus() == OrderStatus.DELIVERED &&
                order.getAssignedDroneId() == null
        ));
        verify(droneRepository).save(argThat(drone ->
                drone.getStatus() == DroneStatus.IDLE &&
                drone.getCurrentOrderId() == null
        ));
    }

    @Test
    void delivered_alreadyDelivered_returnsCurrentStateIdempotently() {
        // Arrange
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.DELIVERED);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act
        Order result = droneService.delivered(DRONE_ID);

        // Assert
        assertNotNull(result);
        assertEquals(OrderStatus.DELIVERED, result.getStatus());
        verify(orderRepository, never()).save(any());
        verify(droneRepository, never()).save(any());
    }

    @Test
    void delivered_orderNotInTransit_throwsConflictException() {
        // Arrange
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.ASSIGNED);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> droneService.delivered(DRONE_ID)
        );

        assertEquals("INVALID_STATE", exception.getCode());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void delivered_noAssignedOrder_throwsConflictException() {
        // Arrange
        testDrone.setCurrentOrderId(null);
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> droneService.delivered(DRONE_ID)
        );

        assertEquals("NO_ASSIGNED_ORDER", exception.getCode());
    }

    @Test
    void delivered_nullDroneId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> droneService.delivered(null)
        );

        assertEquals("Drone ID cannot be null or empty", exception.getMessage());
    }

    // ========== failed tests ==========

    @Test
    void failed_inTransitOrder_marksAsFailedSuccessfully() {
        // Arrange
        testDrone.setStatus(DroneStatus.DELIVERING);
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.IN_TRANSIT);
        testOrder.setAssignedDroneId(DRONE_ID);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);
        when(droneRepository.save(any(Drone.class))).thenReturn(testDrone);

        // Act
        Order result = droneService.failed(DRONE_ID);

        // Assert
        assertNotNull(result);
        verify(orderRepository).save(argThat(order ->
                order.getStatus() == OrderStatus.FAILED &&
                order.getAssignedDroneId() == null
        ));
        verify(droneRepository).save(argThat(drone ->
                drone.getStatus() == DroneStatus.IDLE &&
                drone.getCurrentOrderId() == null
        ));
    }

    @Test
    void failed_alreadyFailed_returnsCurrentStateIdempotently() {
        // Arrange
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.FAILED);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act
        Order result = droneService.failed(DRONE_ID);

        // Assert
        assertNotNull(result);
        assertEquals(OrderStatus.FAILED, result.getStatus());
        verify(orderRepository, never()).save(any());
        verify(droneRepository, never()).save(any());
    }

    @Test
    void failed_orderNotInTransit_throwsConflictException() {
        // Arrange
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.ASSIGNED);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act & Assert
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> droneService.failed(DRONE_ID)
        );

        assertEquals("INVALID_STATE", exception.getCode());
    }

    @Test
    void failed_nullDroneId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> droneService.failed(null)
        );

        assertEquals("Drone ID cannot be null or empty", exception.getMessage());
    }

    // ========== broken tests ==========

    @Test
    void broken_idleDrone_marksBrokenSuccessfully() {
        // Arrange
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(droneRepository.save(any(Drone.class))).thenReturn(testDrone);

        // Act
        Drone result = droneService.broken(DRONE_ID);

        // Assert
        assertNotNull(result);
        verify(droneRepository).save(argThat(drone ->
                drone.getStatus() == DroneStatus.BROKEN
        ));
    }

    @Test
    void broken_droneWithAssignedOrder_handlesHandoffAndMarksBroken() {
        // Arrange
        testDrone.setStatus(DroneStatus.DELIVERING);
        testDrone.setCurrentOrderId(ORDER_ID);
        testDrone.setLatitude(25.0);
        testDrone.setLongitude(47.0);
        testOrder.setStatus(OrderStatus.ASSIGNED);
        testOrder.setAssignedDroneId(DRONE_ID);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);
        when(droneRepository.save(any(Drone.class))).thenReturn(testDrone);

        // Act
        Drone result = droneService.broken(DRONE_ID);

        // Assert
        assertNotNull(result);
        verify(orderRepository).save(argThat(order ->
                order.getStatus() == OrderStatus.PENDING &&
                order.getAssignedDroneId() == null &&
                order.getHandoffLocation() != null
        ));
        verify(droneRepository).save(argThat(drone ->
                drone.getStatus() == DroneStatus.BROKEN &&
                drone.getCurrentOrderId() == null
        ));
    }

    @Test
    void broken_alreadyBroken_returnsCurrentStateIdempotently() {
        // Arrange
        testDrone.setStatus(DroneStatus.BROKEN);
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));

        // Act
        Drone result = droneService.broken(DRONE_ID);

        // Assert
        assertNotNull(result);
        assertEquals(DroneStatus.BROKEN, result.getStatus());
        verify(droneRepository, never()).save(any());
    }

    @Test
    void broken_nullDroneId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> droneService.broken(null)
        );

        assertEquals("Drone ID cannot be null or empty", exception.getMessage());
    }

    // ========== heartbeat tests ==========

    @Test
    void heartbeat_idleDrone_updatesLocationSuccessfully() {
        // Arrange
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(droneRepository.save(any(Drone.class))).thenReturn(testDrone);
        when(droneMapper.toSummary(any(Drone.class))).thenReturn(null);

        // Act
        HeartbeatResponse result = droneService.heartbeat(DRONE_ID, droneLocation);

        // Assert
        assertNotNull(result);
        verify(droneRepository).save(argThat(drone ->
                drone.getLatitude().equals(droneLocation.getLat()) &&
                drone.getLongitude().equals(droneLocation.getLon()) &&
                drone.getLastHeartbeatAt() != null
        ));
    }

    @Test
    void heartbeat_droneWithOrder_updatesLocationAndOrderEta() {
        // Arrange
        testDrone.setStatus(DroneStatus.DELIVERING);
        testDrone.setCurrentOrderId(ORDER_ID);
        testOrder.setStatus(OrderStatus.IN_TRANSIT);

        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));
        when(locationUtils.calculateEta(droneLocation, destination)).thenReturn(Instant.now().plusSeconds(300));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);
        when(droneRepository.save(any(Drone.class))).thenReturn(testDrone);
        when(droneMapper.toSummary(any(Drone.class))).thenReturn(null);
        when(orderMapper.toSummary(any(Order.class))).thenReturn(null);

        // Act
        HeartbeatResponse result = droneService.heartbeat(DRONE_ID, droneLocation);

        // Assert
        assertNotNull(result);
        verify(orderRepository).save(argThat(order ->
                order.getLastKnownLocation() != null &&
                order.getEta() != null
        ));
        verify(droneRepository).save(any(Drone.class));
    }

    @Test
    void heartbeat_nullDroneId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> droneService.heartbeat(null, droneLocation)
        );

        assertEquals("Drone ID cannot be null or empty", exception.getMessage());
    }

    @Test
    void heartbeat_nullLocation_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> droneService.heartbeat(DRONE_ID, null)
        );

        assertEquals("Location cannot be null", exception.getMessage());
    }

    // ========== getCurrentOrder tests ==========

    @Test
    void getCurrentOrder_droneWithOrder_returnsOrder() {
        // Arrange
        testDrone.setCurrentOrderId(ORDER_ID);
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(testOrder));

        // Act
        Optional<Order> result = droneService.getCurrentOrder(DRONE_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(ORDER_ID, result.get().getId());
        verify(droneRepository).findById(DRONE_ID);
        verify(orderRepository).findById(ORDER_ID);
    }

    @Test
    void getCurrentOrder_droneWithoutOrder_returnsEmpty() {
        // Arrange
        testDrone.setCurrentOrderId(null);
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));

        // Act
        Optional<Order> result = droneService.getCurrentOrder(DRONE_ID);

        // Assert
        assertFalse(result.isPresent());
        verify(droneRepository).findById(DRONE_ID);
        verify(orderRepository, never()).findById(anyString());
    }

    @Test
    void getCurrentOrder_droneNotFound_throwsNotFoundException() {
        // Arrange
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.empty());

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> droneService.getCurrentOrder(DRONE_ID)
        );

        assertEquals("DRONE_NOT_FOUND", exception.getCode());
    }

    @Test
    void getCurrentOrder_nullDroneId_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> droneService.getCurrentOrder(null)
        );

        assertEquals("Drone ID cannot be null or empty", exception.getMessage());
    }

    // ========== adminListDrones tests ==========

    @Test
    void adminListDrones_returnsPagedDrones() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<Drone> expectedPage = new PageImpl<>(Arrays.asList(testDrone));
        when(droneRepository.findAll(pageable)).thenReturn(expectedPage);

        // Act
        Page<Drone> result = droneService.adminListDrones(pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(droneRepository).findAll(pageable);
    }

    // ========== adminMarkBroken tests ==========

    @Test
    void adminMarkBroken_delegatesToBrokenMethod() {
        // Arrange
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(droneRepository.save(any(Drone.class))).thenReturn(testDrone);

        // Act
        Drone result = droneService.adminMarkBroken(DRONE_ID);

        // Assert
        assertNotNull(result);
        verify(droneRepository).findById(DRONE_ID);
        verify(droneRepository).save(any(Drone.class));
    }

    // ========== adminMarkFixed tests ==========

    @Test
    void adminMarkFixed_brokenDrone_markAsIdleSuccessfully() {
        // Arrange
        testDrone.setStatus(DroneStatus.BROKEN);
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));
        when(droneRepository.save(any(Drone.class))).thenReturn(testDrone);

        // Act
        Drone result = droneService.adminMarkFixed(DRONE_ID);

        // Assert
        assertNotNull(result);
        verify(droneRepository).save(argThat(drone ->
                drone.getStatus() == DroneStatus.IDLE
        ));
    }

    @Test
    void adminMarkFixed_droneNotFound_throwsNotFoundException() {
        // Arrange
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.empty());

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> droneService.adminMarkFixed(DRONE_ID)
        );

        assertEquals("DRONE_NOT_FOUND", exception.getCode());
    }

    // ========== findById tests ==========

    @Test
    void findById_existingDrone_returnsDrone() {
        // Arrange
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(testDrone));

        // Act
        Optional<Drone> result = droneService.findById(DRONE_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(DRONE_ID, result.get().getId());
        verify(droneRepository).findById(DRONE_ID);
    }

    @Test
    void findById_nonExistentDrone_returnsEmpty() {
        // Arrange
        when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.empty());

        // Act
        Optional<Drone> result = droneService.findById(DRONE_ID);

        // Assert
        assertFalse(result.isPresent());
        verify(droneRepository).findById(DRONE_ID);
    }
}
