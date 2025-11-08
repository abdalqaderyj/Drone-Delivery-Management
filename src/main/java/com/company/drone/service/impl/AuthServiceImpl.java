package com.company.drone.service.impl;

import com.company.drone.model.entity.User;
import com.company.drone.model.enums.UserType;
import com.company.drone.repository.UserRepository;
import com.company.drone.security.JwtService;
import com.company.drone.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Implementation of {@link AuthService} for authentication operations.
 * <p>
 * Handles passwordless authentication by finding or creating users based on
 * name and type, then issuing JWT tokens via {@link JwtService}.
 * </p>
 * <p>
 * This implementation follows SOLID principles:
 * <ul>
 *   <li>Single Responsibility: Only handles authentication logic</li>
 *   <li>Dependency Inversion: Depends on abstractions (repositories, JwtService)</li>
 *   <li>Open/Closed: Extensible via strategy pattern for different auth methods</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final JwtService jwtService;

    /**
     * {@inheritDoc}
     * <p>
     * Implementation notes:
     * <ul>
     *   <li>Finds existing user by name and type, or creates a new one if not found</li>
     *   <li>For drones, also ensures corresponding Drone entity exists (handled elsewhere)</li>
     *   <li>Delegates JWT generation to JwtService with user ID, name, and role claims</li>
     *   <li>Returns token without "Bearer " prefix per TRD specification</li>
     * </ul>
     * </p>
     */
    @Override
    @Transactional
    public String issueToken(String name, UserType type) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be null or empty");
        }
        if (type == null) {
            throw new IllegalArgumentException("User type cannot be null");
        }

        log.debug("Issuing token for user: name={}, type={}", name, type);

        // Find or create user
        User user = userRepository.findByNameAndType(name, type)
                .orElseGet(() -> createUser(name, type));

        // Generate and return JWT token
        String token = jwtService.generateToken(user.getId(), user.getName(), user.getType().name());
        
        log.info("Token issued successfully for user: id={}, name={}, type={}", 
                user.getId(), user.getName(), user.getType());
        
        return token;
    }

    /**
     * Creates a new user in the database.
     * <p>
     * Per TRD, passwords are not used for this assessment. The passwordHash field
     * is left null as authentication is based solely on name and type with assumed
     * upstream allowlist protection.
     * </p>
     *
     * @param name the user name
     * @param type the user type
     * @return the created user entity
     */
    private User createUser(String name, UserType type) {
        log.info("Creating new user: name={}, type={}", name, type);
        
        User user = User.builder()
                .name(name)
                .type(type)
                .passwordHash(null)  // Not used per TRD specification
                .createdAt(Instant.now())
                .build();
        
        return userRepository.save(user);
    }
}
