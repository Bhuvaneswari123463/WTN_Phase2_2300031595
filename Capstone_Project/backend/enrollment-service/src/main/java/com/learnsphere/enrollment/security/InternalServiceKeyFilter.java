package com.learnsphere.enrollment.security;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class InternalServiceKeyFilter extends OncePerRequestFilter {

    public static final String INTERNAL_KEY_HEADER = "X-Internal-Service-Key";

    @Value("${learnsphere.security.internal-service-key:}")
    private String configuredKey;

    private byte[] configuredKeyBytes = new byte[0];

    @PostConstruct
    void init() {
        if (!StringUtils.hasText(configuredKey) || configuredKey.trim().length() < 16) {
            throw new IllegalStateException("INTERNAL_SERVICE_KEY must be configured (min 16 characters)");
        }
        this.configuredKeyBytes = configuredKey.trim().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String provided = request.getHeader(INTERNAL_KEY_HEADER);
        if (!StringUtils.hasText(provided)
                || !MessageDigest.isEqual(configuredKeyBytes, provided.trim().getBytes(StandardCharsets.UTF_8))) {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"status\":403,\"error\":\"Forbidden\",\"code\":\"FORBIDDEN\",\"message\":\"Invalid internal service key\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
