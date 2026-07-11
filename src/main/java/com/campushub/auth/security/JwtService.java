package com.campushub.auth.security;

import com.campushub.auth.entity.Role;
import com.campushub.auth.exception.ExpiredJwtException;
import com.campushub.auth.exception.InvalidJwtException;
import com.campushub.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Objects;
import java.util.Map;
import java.util.UUID;

/**
 * Generates and validates CampusHub JWTs.
 */
@Service
public class JwtService {

    private static final String TOKEN_TYPE_ACCESS = "access";
    private static final String TOKEN_TYPE_REFRESH = "refresh";

    private final JwtProperties jwtProperties;
    private final SecretKey signingKey;

    /**
     * Creates the service.
     *
     * @param jwtProperties JWT configuration values
     */
    public JwtService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;

        String secret = Objects.requireNonNull(jwtProperties.getSecret(), "JWT secret must be configured");
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Generates an access token for the authenticated user.
     *
     * @param userDetails authenticated user details
     * @param role user role
     * @return signed access token
     */
    public String generateAccessToken(UserDetails userDetails, Role role) {
        return buildToken(userDetails, role, TOKEN_TYPE_ACCESS, jwtProperties.getAccessTokenTtl());
    }

    /**
     * Generates a refresh token for the authenticated user.
     *
     * @param userDetails authenticated user details
     * @param role user role
     * @return signed refresh token
     */
    public String generateRefreshToken(UserDetails userDetails, Role role) {
        return buildToken(userDetails, role, TOKEN_TYPE_REFRESH, jwtProperties.getRefreshTokenTtl());
    }

    /**
     * Extracts the email subject from a token.
     *
     * @param token JWT token
     * @return subject email
     */
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    /**
     * Returns the role embedded in the token.
     *
     * @param token JWT token
     * @return role value
     */
    public Role extractRole(String token) {
        String role = extractAllClaims(token).get("role", String.class);
        return Role.valueOf(role);
    }

    /**
     * Returns the token type claim.
     *
     * @param token JWT token
     * @return token type
     */
    public String extractTokenType(String token) {
        return extractAllClaims(token).get("token_type", String.class);
    }

    /**
     * Returns whether the token is expired.
     *
     * @param token JWT token
     * @return true when expired
     */
    public boolean isTokenExpired(String token) {
        try {
            Date expiration = extractAllClaims(token).getExpiration();
            return expiration != null && expiration.before(new Date());
        } catch (ExpiredJwtException exception) {
            return true;
        }
    }

    /**
     * Validates the token against the supplied user details.
     *
     * @param token JWT token
     * @param userDetails authenticated user details
     * @return true when the token is valid
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        String username = extractUsername(token);
        return username.equalsIgnoreCase(userDetails.getUsername()) && !isTokenExpired(token);
    }

    /**
     * Returns the configured access token lifetime in seconds.
     *
     * @return access token lifetime
     */
    public long getAccessTokenTtlSeconds() {
        return jwtProperties.getAccessTokenTtl().toSeconds();
    }

    /**
     * Returns the configured refresh token lifetime in seconds.
     *
     * @return refresh token lifetime
     */
    public long getRefreshTokenTtlSeconds() {
        return jwtProperties.getRefreshTokenTtl().toSeconds();
    }

    private String buildToken(UserDetails userDetails, Role role, String tokenType, java.time.Duration ttl) {
        Instant issuedAt = Instant.now();
        Instant expiration = issuedAt.plus(ttl);

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuer(jwtProperties.getIssuer())
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiration))
                .claims(Map.of(
                        "role", role.name(),
                        "token_type", tokenType
                ))
                .signWith(signingKey)
                .compact();
    }

    private Claims extractAllClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(jwtProperties.getIssuer())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException exception) {
            throw exception;
        } catch (IllegalArgumentException exception) {
            throw new InvalidJwtException("JWT token cannot be empty");
        } catch (io.jsonwebtoken.ExpiredJwtException exception) {
            throw new ExpiredJwtException("JWT token has expired");
        } catch (io.jsonwebtoken.JwtException exception) {
            throw new InvalidJwtException("JWT token is invalid");
        }
    }
}
