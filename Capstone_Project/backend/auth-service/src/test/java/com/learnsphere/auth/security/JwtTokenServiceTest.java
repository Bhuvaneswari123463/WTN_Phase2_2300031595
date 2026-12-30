package com.learnsphere.auth.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.auth.config.AuthProperties;
import com.learnsphere.auth.entity.Account;
import com.learnsphere.auth.entity.AccountStatus;
import com.learnsphere.auth.entity.Role;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtTokenServiceTest {

    private JwtTokenService service;
    private byte[] keyBytes;
    private SecretKey key;

    @BeforeEach
    void setUp() {
        keyBytes = new byte[32];
        new SecureRandom().nextBytes(keyBytes);
        key = Keys.hmacShaKeyFor(keyBytes);

        AuthProperties props = new AuthProperties();
        props.setJwtSecret(Base64.getEncoder().encodeToString(keyBytes));
        props.setJwtIssuer("learnsphere-auth");
        props.setJwtAudience("learnsphere-api");
        props.setAccessExpirationSeconds(900);

        service = new JwtTokenService(props);
        service.init();
    }

    @Test
    void issuesAndValidatesTokenWithIssuerAndAudience() {
        Account account = new Account();
        account.setId("acc-1");
        account.setEmail("s@learnsphere.test");
        account.setRole(Role.STUDENT);
        account.setStatus(AccountStatus.ACTIVE);
        account.setInstructorApproved(false);

        String token = service.generateAccessToken(account);
        JwtTokenService.ParsedJwt parsed = service.parseAndValidate(token);

        assertThat(parsed).isNotNull();
        assertThat(parsed.userId()).isEqualTo("acc-1");
        assertThat(parsed.role()).isEqualTo("STUDENT");
    }

    @Test
    void rejectsExpiredWrongAudienceWrongIssuerAndDeactivatedTokens() {
        Instant now = Instant.now();
        String expired = Jwts.builder()
                .issuer("learnsphere-auth").audience().add("learnsphere-api").and()
                .subject("acc-1").claim("role", "STUDENT").claim("status", "ACTIVE")
                .issuedAt(Date.from(now.minusSeconds(600))).expiration(Date.from(now.minusSeconds(10)))
                .signWith(key).compact();
        String wrongAud = Jwts.builder()
                .issuer("learnsphere-auth").audience().add("wrong-aud").and()
                .subject("acc-1").claim("role", "STUDENT").claim("status", "ACTIVE")
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(300)))
                .signWith(key).compact();
        String wrongIss = Jwts.builder()
                .issuer("other-iss").audience().add("learnsphere-api").and()
                .subject("acc-1").claim("role", "STUDENT").claim("status", "ACTIVE")
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(300)))
                .signWith(key).compact();
        String deactivated = Jwts.builder()
                .issuer("learnsphere-auth").audience().add("learnsphere-api").and()
                .subject("acc-1").claim("role", "STUDENT").claim("status", "DEACTIVATED")
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(300)))
                .signWith(key).compact();

        assertThat(service.parseAndValidate(expired)).isNull();
        assertThat(service.parseAndValidate(wrongAud)).isNull();
        assertThat(service.parseAndValidate(wrongIss)).isNull();
        assertThat(service.parseAndValidate(deactivated)).isNull();
        assertThat(service.parseAndValidate("not-a-jwt")).isNull();
    }
}
