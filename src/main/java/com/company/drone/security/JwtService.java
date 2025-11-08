package com.company.drone.security;

import com.company.drone.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Service for JWT token generation, parsing, and validation.
 * <p>
 * Responsibilities:
 * <ul>
 *   <li>Generate JWT tokens with custom claims (sub, name, role)</li>
 *   <li>Parse and validate JWT tokens from Authorization header</li>
 *   <li>Extract claims (user ID, name, role) from tokens</li>
 *   <li>Handle token expiration and signature verification</li>
 * </ul>
 * </p>
 * <p>
 * Token Format:
 * <ul>
 *   <li>Algorithm: HS256 (HMAC with SHA-256)</li>
 *   <li>Claims: sub (user ID), name (username), role (user type)</li>
 *   <li>Expiration: configurable via JWT_EXP_MIN (default 60 minutes)</li>
 * </ul>
 * </p>
 *
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Slf4j
@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expirationMinutes;

    /**
     * Constructs JwtService with configuration from environment variables.
     *
     * @param secret JWT secret key for HS256 signing (from JWT_SECRET env var)
     * @param expirationMinutes token expiration time in minutes (from JWT_EXP_MIN env var, default 60)
     */
    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-minutes:60}") long expirationMinutes) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    /**
     * Generates a JWT token for the given user.
     *
     * @param userId the user's unique identifier (will be set as 'sub' claim)
     * @param name the user's name (will be set as 'name' claim)
     * @param role the user's role/type (will be set as 'role' claim)
     * @return the generated JWT token string (without "Bearer " prefix)
     */
    public String generateToken(String userId, String name, String role) {
        Instant now = Instant.now();
        Instant expiration = now.plusSeconds(expirationMinutes * 60);

        Map<String, Object> claims = new HashMap<>();
        claims.put("name", name);
        claims.put("role", role);

        String token = Jwts.builder()
                .subject(userId)
                .claims(claims)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(secretKey)
                .compact();

        log.debug("Generated JWT for user {} with role {}, expires at {}", userId, role, expiration);
        return token;
    }

    /**
     * Validates and parses a JWT token.
     * <p>
     * Verifies signature and expiration. Throws UnauthorizedException if invalid.
     * </p>
     *
     * @param token the JWT token string
     * @return parsed claims from the token
     * @throws UnauthorizedException if token is invalid, expired, or malformed
     */
    public Claims validateAndParseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            log.warn("JWT token expired: {}", e.getMessage());
            throw new UnauthorizedException("TOKEN_EXPIRED", "JWT token has expired");
        } catch (SignatureException e) {
            log.warn("JWT signature validation failed: {}", e.getMessage());
            throw new UnauthorizedException("INVALID_SIGNATURE", "JWT signature is invalid");
        } catch (MalformedJwtException e) {
            log.warn("Malformed JWT token: {}", e.getMessage());
            throw new UnauthorizedException("MALFORMED_TOKEN", "JWT token is malformed");
        } catch (UnsupportedJwtException e) {
            log.warn("Unsupported JWT token: {}", e.getMessage());
            throw new UnauthorizedException("UNSUPPORTED_TOKEN", "JWT token is unsupported");
        } catch (IllegalArgumentException e) {
            log.warn("JWT token is empty or null: {}", e.getMessage());
            throw new UnauthorizedException("INVALID_TOKEN", "JWT token is invalid");
        }
    }

    /**
     * Extracts the user ID (subject) from JWT claims.
     *
     * @param claims the parsed JWT claims
     * @return the user ID
     */
    public String extractUserId(Claims claims) {
        return claims.getSubject();
    }

    /**
     * Extracts the user name from JWT claims.
     *
     * @param claims the parsed JWT claims
     * @return the user name
     */
    public String extractName(Claims claims) {
        return claims.get("name", String.class);
    }

    /**
     * Extracts the user role from JWT claims.
     *
     * @param claims the parsed JWT claims
     * @return the user role (ADMIN, ENDUSER, or DRONE)
     */
    public String extractRole(Claims claims) {
        return claims.get("role", String.class);
    }
}
