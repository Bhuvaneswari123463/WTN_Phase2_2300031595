package com.learnsphere.gateway.security;

import com.learnsphere.gateway.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class JwtTokenValidator {

    private final JwtProperties jwtProperties;
    private SecretKey signingKey;

    public JwtTokenValidator(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    @PostConstruct
    void init() {
        if (!jwtProperties.isEnabled()) {
            return;
        }
        String secret = jwtProperties.getSecret();
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException(
                    "JWT_SECRET environment variable must be configured when JWT validation is enabled");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("JWT_SECRET must be a valid Base64-encoded key", ex);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must decode to at least 32 bytes (256 bits) for HS256");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public JwtClaims validate(String token) {
        if (!jwtProperties.isEnabled()) {
            throw new IllegalStateException("JWT validation is disabled");
        }
        if (!StringUtils.hasText(token)) {
            throw new JwtValidationException("UNAUTHORIZED", "Missing bearer token");
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(jwtProperties.getIssuer())
                    .requireAudience(jwtProperties.getAudience())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String userId = claims.getSubject();
            String email = claims.get("email", String.class);
            String role = claims.get("role", String.class);
            String status = claims.get("status", String.class);

            if (!StringUtils.hasText(userId) || !StringUtils.hasText(role)) {
                throw new JwtValidationException("TOKEN_INVALID", "Access token is missing required claims");
            }
            if (StringUtils.hasText(status) && !"ACTIVE".equalsIgnoreCase(status)) {
                throw new JwtValidationException("TOKEN_INVALID", "Account is not active");
            }
            return new JwtClaims(userId, email == null ? "" : email, role, status == null ? "" : status);
        } catch (ExpiredJwtException ex) {
            throw new JwtValidationException("TOKEN_EXPIRED", "Access token has expired", ex);
        } catch (JwtValidationException ex) {
            throw ex;
        } catch (JwtException | IllegalArgumentException ex) {
            throw new JwtValidationException("TOKEN_INVALID", "Access token is invalid", ex);
        }
    }
}
