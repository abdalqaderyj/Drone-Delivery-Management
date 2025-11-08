package com.company.drone.dto.request;

import com.company.drone.model.enums.UserType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for user authentication.
 * <p>
 * Per client specification, authentication is passwordless for this assessment.
 * JWT tokens are issued based solely on name and type, assuming an upstream
 * allowlist mechanism.
 * </p>
 * <p>
 * Example:
 * <pre>
 * {
 *   "name": "drone-001",
 *   "type": "DRONE"
 * }
 * </pre>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    /**
     * The user's unique name within their type.
     * Used to identify the principal (admin, enduser, or drone).
     */
    @NotBlank(message = "Name is required")
    private String name;

    /**
     * The type of user attempting to authenticate.
     * Must be one of: ADMIN, ENDUSER, or DRONE.
     */
    @NotNull(message = "User type is required")
    private UserType type;
}
