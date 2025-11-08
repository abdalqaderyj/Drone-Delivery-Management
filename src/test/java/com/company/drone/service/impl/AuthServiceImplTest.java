package com.company.drone.service.impl;

import com.company.drone.model.entity.User;
import com.company.drone.model.enums.UserType;
import com.company.drone.repository.UserRepository;
import com.company.drone.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AuthServiceImpl}.
 * <p>
 * Uses Mockito to mock repository and JWT service dependencies.
 * Tests follow the naming convention: methodName_behavior_expectedResult
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private User testUser;
    private static final String TEST_NAME = "test-user";
    private static final String TEST_TOKEN = "test.jwt.token";
    private static final String TEST_USER_ID = "user123";

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(TEST_USER_ID)
                .name(TEST_NAME)
                .type(UserType.ENDUSER)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void issueToken_existingUser_returnsToken() {
        // Arrange
        when(userRepository.findByNameAndType(TEST_NAME, UserType.ENDUSER))
                .thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(TEST_USER_ID, TEST_NAME, "ENDUSER"))
                .thenReturn(TEST_TOKEN);

        // Act
        String token = authService.issueToken(TEST_NAME, UserType.ENDUSER);

        // Assert
        assertNotNull(token);
        assertEquals(TEST_TOKEN, token);
        verify(userRepository).findByNameAndType(TEST_NAME, UserType.ENDUSER);
        verify(userRepository, never()).save(any());
        verify(jwtService).generateToken(TEST_USER_ID, TEST_NAME, "ENDUSER");
    }

    @Test
    void issueToken_newUser_createsUserAndReturnsToken() {
        // Arrange
        when(userRepository.findByNameAndType(TEST_NAME, UserType.ADMIN))
                .thenReturn(Optional.empty());
        when(userRepository.save(any(User.class)))
                .thenReturn(testUser);
        when(jwtService.generateToken(TEST_USER_ID, TEST_NAME, "ENDUSER"))
                .thenReturn(TEST_TOKEN);

        // Act
        String token = authService.issueToken(TEST_NAME, UserType.ADMIN);

        // Assert
        assertNotNull(token);
        assertEquals(TEST_TOKEN, token);
        verify(userRepository).findByNameAndType(TEST_NAME, UserType.ADMIN);
        verify(userRepository).save(argThat(user ->
                user.getName().equals(TEST_NAME) &&
                user.getType() == UserType.ADMIN &&
                user.getPasswordHash() == null &&
                user.getCreatedAt() != null
        ));
        verify(jwtService).generateToken(anyString(), anyString(), anyString());
    }

    @Test
    void issueToken_droneUser_createsUserAndReturnsToken() {
        // Arrange
        User droneUser = User.builder()
                .id("drone123")
                .name("drone-001")
                .type(UserType.DRONE)
                .createdAt(Instant.now())
                .build();

        when(userRepository.findByNameAndType("drone-001", UserType.DRONE))
                .thenReturn(Optional.empty());
        when(userRepository.save(any(User.class)))
                .thenReturn(droneUser);
        when(jwtService.generateToken("drone123", "drone-001", "DRONE"))
                .thenReturn(TEST_TOKEN);

        // Act
        String token = authService.issueToken("drone-001", UserType.DRONE);

        // Assert
        assertNotNull(token);
        assertEquals(TEST_TOKEN, token);
        verify(userRepository).findByNameAndType("drone-001", UserType.DRONE);
        verify(userRepository).save(any(User.class));
        verify(jwtService).generateToken("drone123", "drone-001", "DRONE");
    }

    @Test
    void issueToken_nullName_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> authService.issueToken(null, UserType.ENDUSER)
        );

        assertEquals("Name cannot be null or empty", exception.getMessage());
        verify(userRepository, never()).findByNameAndType(anyString(), any());
        verify(jwtService, never()).generateToken(anyString(), anyString(), anyString());
    }

    @Test
    void issueToken_emptyName_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> authService.issueToken("", UserType.ENDUSER)
        );

        assertEquals("Name cannot be null or empty", exception.getMessage());
        verify(userRepository, never()).findByNameAndType(anyString(), any());
        verify(jwtService, never()).generateToken(anyString(), anyString(), anyString());
    }

    @Test
    void issueToken_whitespaceOnlyName_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> authService.issueToken("   ", UserType.ENDUSER)
        );

        assertEquals("Name cannot be null or empty", exception.getMessage());
        verify(userRepository, never()).findByNameAndType(anyString(), any());
        verify(jwtService, never()).generateToken(anyString(), anyString(), anyString());
    }

    @Test
    void issueToken_nullType_throwsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> authService.issueToken(TEST_NAME, null)
        );

        assertEquals("User type cannot be null", exception.getMessage());
        verify(userRepository, never()).findByNameAndType(anyString(), any());
        verify(jwtService, never()).generateToken(anyString(), anyString(), anyString());
    }

    @Test
    void issueToken_adminUser_returnsToken() {
        // Arrange
        User adminUser = User.builder()
                .id("admin123")
                .name("admin")
                .type(UserType.ADMIN)
                .createdAt(Instant.now())
                .build();

        when(userRepository.findByNameAndType("admin", UserType.ADMIN))
                .thenReturn(Optional.of(adminUser));
        when(jwtService.generateToken("admin123", "admin", "ADMIN"))
                .thenReturn(TEST_TOKEN);

        // Act
        String token = authService.issueToken("admin", UserType.ADMIN);

        // Assert
        assertNotNull(token);
        assertEquals(TEST_TOKEN, token);
        verify(userRepository).findByNameAndType("admin", UserType.ADMIN);
        verify(jwtService).generateToken("admin123", "admin", "ADMIN");
    }
}
