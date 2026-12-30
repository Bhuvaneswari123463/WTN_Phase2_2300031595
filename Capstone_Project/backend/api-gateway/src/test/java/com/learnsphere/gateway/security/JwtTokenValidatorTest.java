package com.learnsphere.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.learnsphere.gateway.config.JwtProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtTokenValidatorTest {

    private String base64Secret;
    private SecretKey signingKey;
    private JwtTokenValidator validator;

    @BeforeEach
    void setUp() {
        byte[] keyBytes = new byte[32];
        new SecureRandom().nextBytes(keyBytes);
        this.base64Secret = Base64.getEncoder().encodeToString(keyBytes);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);

        JwtProperties props = new JwtProperties();
        props.setEnabled(true);
        props.setSecret(base64Secret);
        props.setIssuer("learnsphere-auth");
        props.setAudience("learnsphere-api");

        this.validator = new JwtTokenValidator(props);
        this.validator.init();
    }

    @Test
    void validatesWellFormedActiveToken() {
        Instant now = Instant.now();
        String token = Jwts.builder()
                .issuer("learnsphere-auth")
                .audience().add("learnsphere-api").and()
                .subject("user-123")
                .claim("email", "student@learnsphere.test")
                .claim("role", "STUDENT")
                .claim("status", "ACTIVE")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(signingKey)
                .compact();

        JwtClaims claims = validator.validate(token);
        assertThat(claims.userId()).isEqualTo("user-123");
        assertThat(claims.email()).isEqualTo("student@learnsphere.test");
        assertThat(claims.role()).isEqualTo("STUDENT");
        assertThat(claims.status()).isEqualTo("ACTIVE");
    }

    @Test
    void rejectsWrongAudienceToken() {
        Instant now = Instant.now();
        String token = Jwts.builder()
                .issuer("learnsphere-auth")
                .audience().add("other-service").and()
                .subject("user-123")
                .claim("role", "STUDENT")
                .claim("status", "ACTIVE")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(signingKey)
                .compact();

        assertThatThrownBy(() -> validator.validate(token))
                .isInstanceOf(JwtValidationException.class)
                .extracting("errorCode")
                .isEqualTo("TOKEN_INVALID");
    }

    @Test
    void rejectsExpiredTokenWithTokenExpiredCode() {
        Instant now = Instant.now();
        String token = Jwts.builder()
                .issuer("learnsphere-auth")
                .audience().add("learnsphere-api").and()
                .subject("user-123")
                .claim("role", "STUDENT")
                .claim("status", "ACTIVE")
                .issuedAt(Date.from(now.minusSeconds(600)))
                .expiration(Date.from(now.minusSeconds(60)))
                .signWith(signingKey)
                .compact();

        assertThatThrownBy(() -> validator.validate(token))
                .isInstanceOf(JwtValidationException.class)
                .extracting("errorCode")
                .isEqualTo("TOKEN_EXPIRED");
    }

    @Test
    void rejectsTokenSignedWithWrongKey() {
        byte[] otherKey = new byte[32];
        new SecureRandom().nextBytes(otherKey);
        Instant now = Instant.now();
        String token = Jwts.builder()
                .issuer("learnsphere-auth")
                .audience().add("learnsphere-api").and()
                .subject("user-123")
                .claim("role", "ADMIN")
                .claim("status", "ACTIVE")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(Keys.hmacShaKeyFor(otherKey))
                .compact();

        assertThatThrownBy(() -> validator.validate(token))
                .isInstanceOf(JwtValidationException.class)
                .extracting("errorCode")
                .isEqualTo("TOKEN_INVALID");
    }

    @Test
    void rejectsSuspendedAccountToken() {
        Instant now = Instant.now();
        String token = Jwts.builder()
                .issuer("learnsphere-auth")
                .audience().add("learnsphere-api").and()
                .subject("user-123")
                .claim("role", "STUDENT")
                .claim("status", "DEACTIVATED")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(signingKey)
                .compact();

        assertThatThrownBy(() -> validator.validate(token))
                .isInstanceOf(JwtValidationException.class)
                .extracting("errorCode")
                .isEqualTo("TOKEN_INVALID");
    }

    @Test
    void failsFastWhenSecretMissingAndValidationEnabled() {
        JwtProperties props = new JwtProperties();
        props.setEnabled(true);
        props.setSecret("");
        JwtTokenValidator unconfigured = new JwtTokenValidator(props);

        assertThatThrownBy(unconfigured::init)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }
}
