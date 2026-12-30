package com.learnsphere.auth.security;

import com.learnsphere.auth.config.AuthProperties;
import com.learnsphere.auth.entity.Account;
import com.learnsphere.auth.entity.AccountStatus;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class JwtTokenService {

    private final AuthProperties props;
    private SecretKey signingKey;

    public JwtTokenService(AuthProperties props) {
        this.props = props;
    }

    @PostConstruct
    void init() {
        if (!StringUtils.hasText(props.getJwtSecret())) {
            throw new IllegalStateException("JWT_SECRET environment variable must be configured");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(props.getJwtSecret().trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("JWT_SECRET must be valid Base64", ex);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must decode to at least 32 bytes (256 bits) for HS256");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(Account account) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(props.getAccessExpirationSeconds());
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(props.getJwtIssuer())
                .audience().add(props.getJwtAudience()).and()
                .subject(account.getId())
                .claim("email", account.getEmail())
                .claim("role", account.getRole().name())
                .claim("status", account.getStatus().name())
                .claim("instructorApproved", account.isInstructorApproved())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();
    }

    public ParsedJwt parseAndValidate(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(props.getJwtIssuer())
                    .requireAudience(props.getJwtAudience())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String userId = claims.getSubject();
            String role = claims.get("role", String.class);
            String status = claims.get("status", String.class);
            if (!StringUtils.hasText(userId) || !StringUtils.hasText(role)
                    || !AccountStatus.ACTIVE.name().equalsIgnoreCase(status)) {
                return null;
            }
            return new ParsedJwt(userId, role.toUpperCase());
        } catch (ExpiredJwtException ex) {
            return null;
        } catch (JwtException | IllegalArgumentException ex) {
            return null;
        }
    }

    public record ParsedJwt(String userId, String role) {
    }
}
