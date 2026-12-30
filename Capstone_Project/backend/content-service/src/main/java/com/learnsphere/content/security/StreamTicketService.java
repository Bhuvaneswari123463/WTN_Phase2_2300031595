package com.learnsphere.content.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Issues short-lived (2 minute) single-file streaming tickets so HTML5 video players
 * can perform native HTTP 206 Range seeking without placing long-lived JWTs in URLs.
 */
@Component
public class StreamTicketService {

    private static final long TICKET_TTL_SECONDS = 120L;
    private static final String TICKET_AUDIENCE = "learnsphere-stream";

    @Value("${learnsphere.security.jwt.secret:}")
    private String jwtSecret;

    @Value("${learnsphere.security.jwt.issuer:learnsphere-auth}")
    private String jwtIssuer;

    private SecretKey signingKey;

    @PostConstruct
    void init() {
        if (!StringUtils.hasText(jwtSecret)) {
            throw new IllegalStateException("JWT_SECRET must be configured");
        }
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret.trim()));
    }

    public String issueTicket(String assetId, String userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(jwtIssuer)
                .audience().add(TICKET_AUDIENCE).and()
                .subject(assetId)
                .claim("uid", userId == null ? "public" : userId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(TICKET_TTL_SECONDS)))
                .signWith(signingKey)
                .compact();
    }

    public boolean verifyTicket(String ticket, String expectedAssetId) {
        if (!StringUtils.hasText(ticket) || !StringUtils.hasText(expectedAssetId)) {
            return false;
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(jwtIssuer)
                    .requireAudience(TICKET_AUDIENCE)
                    .build()
                    .parseSignedClaims(ticket.trim())
                    .getPayload();
            return expectedAssetId.equals(claims.getSubject());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }
}
