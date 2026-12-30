package com.learnsphere.gateway.filter;

import com.learnsphere.gateway.exception.GatewayErrorResponseWriter;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class InternalPathAndHeaderSanitizationWebFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(InternalPathAndHeaderSanitizationWebFilter.class);

    public static final List<String> STRIPPED_IDENTITY_HEADERS = List.of(
            "X-Internal-Service-Key",
            "X-User-Id",
            "X-User-Email",
            "X-User-Role",
            "X-User-Status"
    );

    private final GatewayErrorResponseWriter errorWriter;

    public InternalPathAndHeaderSanitizationWebFilter(GatewayErrorResponseWriter errorWriter) {
        this.errorWriter = errorWriter;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String rawPath = exchange.getRequest().getURI().getRawPath();
        String decodedPath = exchange.getRequest().getPath().pathWithinApplication().value();

        if (isInternalPath(rawPath) || isInternalPath(decodedPath)) {
            log.warn("Blocked external attempt to access internal path: {} {}",
                    exchange.getRequest().getMethod(), decodedPath);
            return errorWriter.write(
                    exchange,
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "Access to internal service endpoints is forbidden");
        }

        ServerHttpRequest sanitized = exchange.getRequest()
                .mutate()
                .headers(headers -> STRIPPED_IDENTITY_HEADERS.forEach(headers::remove))
                .build();

        return chain.filter(exchange.mutate().request(sanitized).build());
    }

    private boolean isInternalPath(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }
        String normalized;
        try {
            normalized = URI.create(path).normalize().getPath();
        } catch (IllegalArgumentException ex) {
            normalized = path;
        }
        String lower = normalized.toLowerCase(Locale.ROOT);
        if (lower.equals("/internal") || lower.startsWith("/internal/") || lower.contains("/internal/")) {
            return true;
        }
        return lower.endsWith("/internal");
    }
}
