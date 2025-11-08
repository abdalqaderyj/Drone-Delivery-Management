package com.company.drone.config;

import com.company.drone.exception.UnauthorizedException;
import com.company.drone.security.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * JWT authentication filter for extracting and validating JWT tokens from requests.
 * <p>
 * Responsibilities:
 * <ul>
 *   <li>Extract JWT token from Authorization header (Bearer scheme)</li>
 *   <li>Validate token signature and expiration via JwtService</li>
 *   <li>Extract user ID, name, and role from token claims</li>
 *   <li>Set Spring Security authentication context for the request</li>
 *   <li>Handle authentication failures gracefully</li>
 * </ul>
 * </p>
 * <p>
 * The filter is applied to all requests except public endpoints (configured in SecurityConfig).
 * Authentication failures result in UnauthorizedException which is handled by GlobalExceptionHandler.
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    /**
     * Processes each request to extract and validate JWT token.
     * <p>
     * If a valid token is present, sets the authentication in SecurityContext.
     * If the token is invalid or missing, the request continues without authentication
     * (authorization will be handled by SecurityConfig rules).
     * </p>
     *
     * @param request the HTTP request
     * @param response the HTTP response
     * @param filterChain the filter chain
     * @throws ServletException if a servlet error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        try {
            String token = extractTokenFromRequest(request);

            if (token != null) {
                // Validate and parse token
                Claims claims = jwtService.validateAndParseToken(token);

                // Extract claims
                String userId = jwtService.extractUserId(claims);
                String name = jwtService.extractName(claims);
                String role = jwtService.extractRole(claims);

                // Create authentication with role as authority
                SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role);
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userId, null, Collections.singletonList(authority));
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                // Set authentication in context
                SecurityContextHolder.getContext().setAuthentication(authentication);

                log.debug("Authenticated user: {} (name: {}, role: {})", userId, name, role);
            }
        } catch (UnauthorizedException e) {
            // Log and let the exception propagate to GlobalExceptionHandler
            log.warn("JWT authentication failed: {}", e.getMessage());
            // Clear any partial authentication
            SecurityContextHolder.clearContext();
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error during JWT authentication", e);
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Extracts the JWT token from the Authorization header.
     * <p>
     * Expected header format: "Authorization: Bearer <token>"
     * </p>
     *
     * @param request the HTTP request
     * @return the JWT token string, or null if not present or malformed
     */
    private String extractTokenFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader(AUTHORIZATION_HEADER);

        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            return authHeader.substring(BEARER_PREFIX.length());
        }

        return null;
    }
}
