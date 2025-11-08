package com.company.drone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

/**
 * Main Spring Boot application entry point for the Drone Delivery Management System.
 * <p>
 * This application provides a RESTful API for managing drone deliveries with:
 * <ul>
 *   <li>JWT-based authentication and authorization</li>
 *   <li>MongoDB persistence for users, drones, and orders</li>
 *   <li>Role-based access control (ADMIN, ENDUSER, DRONE)</li>
 *   <li>Real-time drone tracking and order management</li>
 * </ul>
 * </p>
 * <p>
 * Configuration is externalized via environment variables and application properties.
 * See application.yml for default configurations and required environment variables.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@SpringBootApplication
@EnableMongoAuditing
public class DroneDeliveryApplication {

    /**
     * Main entry point for the Spring Boot application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(DroneDeliveryApplication.class, args);
    }
}
