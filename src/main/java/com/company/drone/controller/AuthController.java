package com.company.drone.controller;

import com.company.drone.dto.request.LoginRequest;
import com.company.drone.dto.response.LoginResponse;
import com.company.drone.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for authentication operations.
 * <p>
 * Provides endpoints for:
 * <ul>
 *   <li>User/drone login with JWT token issuance</li>
 * </ul>
 * </p>
 * <p>
 * Authentication is passwordless per TRD specification, based solely on
 * name and type, assuming upstream allowlist protection.
 * </p>
 * <p>
 * All endpoints are public (no authentication required).
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication", description = "Authentication and JWT token management")
public class AuthController {

    private final AuthService authService;

    /**
     * Authenticates a user or drone and issues a JWT token.
     * <p>
     * Passwordless authentication: only name and type are required.
     * Creates user if not already present in the database.
     * </p>
     * <p>
     * Example request:
     * <pre>
     * POST /auth/login
     * {
     *   "name": "drone-001",
     *   "type": "DRONE"
     * }
     * </pre>
     * </p>
     * <p>
     * Example response:
     * <pre>
     * {
     *   "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
     * }
     * </pre>
     * </p>
     * <p>
     * Clients should include the token in subsequent requests:
     * {@code Authorization: Bearer <token>}
     * </p>
     *
     * @param request login request containing name and type
     * @return login response containing JWT token (without "Bearer " prefix)
     */
    @PostMapping("/login")
    @Operation(
            summary = "Login and obtain JWT token",
            description = "Passwordless authentication endpoint that issues a JWT token based on name and type. " +
                          "Assumes upstream allowlist protection. Creates user if not already registered."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Login successful, JWT token issued",
                    content = @Content(schema = @Schema(implementation = LoginResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request (missing name or type)",
                    content = @Content
            )
    })
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("Login request: name={}, type={}", request.getName(), request.getType());
        
        String token = authService.issueToken(request.getName(), request.getType());
        
        LoginResponse response = LoginResponse.builder()
                .token(token)
                .build();
        
        log.info("Login successful: name={}, type={}", request.getName(), request.getType());
        
        return ResponseEntity.ok(response);
    }
}
