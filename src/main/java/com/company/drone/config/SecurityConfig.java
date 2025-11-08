package com.company.drone.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security configuration for the drone delivery system.
 * <p>
 * Configures:
 * <ul>
 *   <li>Stateless JWT-based authentication (no sessions)</li>
 *   <li>Role-based access control for endpoints</li>
 *   <li>CORS and CSRF settings</li>
 *   <li>JwtAuthFilter integration</li>
 * </ul>
 * </p>
 * <p>
 * Authorization Rules:
 * <ul>
 *   <li>Public: POST /auth/login, Swagger UI, Actuator health</li>
 *   <li>ROLE_ENDUSER: /orders/** (create, get own, delete own)</li>
 *   <li>ROLE_DRONE: /drones/** (reserve, pickup, delivered, failed, broken, heartbeat)</li>
 *   <li>ROLE_ADMIN: /admin/** (manage all orders and drones)</li>
 * </ul>
 * </p>
 * <p>
 * Note: Additional authorization logic (e.g., ownership checks, path ID matching)
 * is enforced at the service layer.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    /**
     * Configures the security filter chain.
     *
     * @param http the HttpSecurity configuration
     * @return the configured SecurityFilterChain
     * @throws Exception if configuration fails
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Disable CSRF for stateless API
                .csrf(AbstractHttpConfigurer::disable)
                
                // Configure authorization rules
                .authorizeHttpRequests(auth -> auth
                        // Public endpoints
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        
                        // Enduser endpoints
                        .requestMatchers("/orders/**").hasRole("ENDUSER")
                        
                        // Drone endpoints
                        .requestMatchers("/drones/**").hasRole("DRONE")
                        
                        // Admin endpoints
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        
                        // All other requests require authentication
                        .anyRequest().authenticated()
                )
                
                // Stateless session management (JWT-based)
                .sessionManagement(session -> 
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                
                // Add JWT filter before Spring Security's authentication filter
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
