package com.company.drone.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 3.0 configuration for the Drone Delivery Management API.
 * <p>
 * Configures:
 * <ul>
 *   <li>API metadata (title, description, version, contact)</li>
 *   <li>JWT Bearer token security scheme</li>
 *   <li>Server information</li>
 * </ul>
 * </p>
 * <p>
 * The generated OpenAPI specification is available at:
 * <ul>
 *   <li>JSON: /v3/api-docs</li>
 *   <li>Swagger UI: /swagger-ui.html</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Drone Delivery Management API",
                version = "1.0.0",
                description = """
                        RESTful API for managing drone delivery operations.
                        
                        ## Features
                        - JWT-based authentication (passwordless for assessment)
                        - Role-based access control (ADMIN, ENDUSER, DRONE)
                        - Real-time drone tracking with heartbeat updates
                        - Order lifecycle management (create, assign, pickup, deliver, fail, cancel)
                        - Broken drone handoff with location-based reassignment
                        - Admin operations for monitoring and intervention
                        
                        ## Authentication
                        1. Obtain a JWT token via POST /auth/login with {"name": "...", "type": "ADMIN|ENDUSER|DRONE"}
                        2. Include the token in all subsequent requests: Authorization: Bearer <token>
                        
                        ## Business Rules
                        - A drone can hold at most one job at a time
                        - Endusers can cancel orders only when PENDING or ASSIGNED
                        - Broken drones release orders back to PENDING with handoff location
                        - Pickup requires drone to be within configured radius of origin/handoff location
                        - ETA is calculated using Haversine distance and configured average speed
                        """,
                contact = @Contact(
                        name = "Drone Delivery System",
                        email = "support@dronedelivery.example.com"
                )
        ),
        servers = {
                @Server(
                        url = "http://localhost:8080",
                        description = "Local development server"
                ),
                @Server(
                        url = "https://api.dronedelivery.example.com",
                        description = "Production server"
                )
        }
)
@SecurityScheme(
        name = "Bearer Authentication",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "JWT authentication token obtained from POST /auth/login. " +
                      "The token should be included in the Authorization header as: Bearer <token>"
)
public class OpenApiConfig {
    // Configuration is done via annotations
}
