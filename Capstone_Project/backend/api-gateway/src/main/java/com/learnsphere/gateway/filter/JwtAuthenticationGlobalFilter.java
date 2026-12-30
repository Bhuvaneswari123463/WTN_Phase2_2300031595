package com.learnsphere.gateway.filter;

import com.learnsphere.gateway.config.JwtProperties;
import com.learnsphere.gateway.exception.GatewayErrorResponseWriter;
import com.learnsphere.gateway.security.JwtTokenValidator;
import com.learnsphere.gateway.security.JwtValidationException;
import java.util.List;
import java.util.Locale;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthenticationGlobalFilter implements GlobalFilter, Ordered {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtProperties jwtProperties;
    private final JwtTokenValidator jwtTokenValidator;
    private final GatewayErrorResponseWriter errorWriter;
    private final List<CompiledPublicRoute> publicRoutes;

    public JwtAuthenticationGlobalFilter(
            JwtProperties jwtProperties,
            JwtTokenValidator jwtTokenValidator,
            GatewayErrorResponseWriter errorWriter
    ) {
        this.jwtProperties = jwtProperties;
        this.jwtTokenValidator = jwtTokenValidator;
        this.errorWriter = errorWriter;
        PathPatternParser parser = new PathPatternParser();
        this.publicRoutes = jwtProperties.getPublicRoutes().stream()
                .filter(route -> StringUtils.hasText(route.getPattern()))
                .map(route -> new CompiledPublicRoute(
                        route.getMethod() == null ? null : route.getMethod().trim().toUpperCase(Locale.ROOT),
                        parser.parse(route.getPattern().trim())))
                .toList();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!jwtProperties.isEnabled()) {
            return chain.filter(exchange);
        }
        HttpMethod method = exchange.getRequest().getMethod();
        if (method == HttpMethod.OPTIONS || isPublicRoute(exchange)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith(BEARER_PREFIX)) {
            return errorWriter.write(
                    exchange,
                    HttpStatus.UNAUTHORIZED,
                    "UNAUTHORIZED",
                    "Authentication is required to access this resource");
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        try {
            jwtTokenValidator.validate(token);
        } catch (JwtValidationException ex) {
            return errorWriter.write(
                    exchange,
                    HttpStatus.UNAUTHORIZED,
                    ex.getErrorCode(),
                    ex.getMessage());
        }

        // Validate at the edge and forward ONLY the signed Authorization bearer token;
        // downstream microservices independently validate the JWT and never trust X-User-* headers.
        return chain.filter(exchange);
    }

    private boolean isPublicRoute(ServerWebExchange exchange) {
        HttpMethod method = exchange.getRequest().getMethod();
        String methodName = method != null ? method.name() : "";
        PathContainer path = exchange.getRequest().getPath().pathWithinApplication();
        String rawPath = path.value();

        // Allow public GET /api/courses/{idOrSlug} and /api/courses/{id}/sections while keeping
        // /api/courses/admin/** and /api/courses/instructor/** strictly protected.
        if ("GET".equals(methodName)
                && !rawPath.equals("/api/courses/admin")
                && !rawPath.startsWith("/api/courses/admin/")
                && !rawPath.equals("/api/courses/instructor")
                && !rawPath.startsWith("/api/courses/instructor/")) {
            if (rawPath.matches("^/api/courses/[^/]+$") || rawPath.matches("^/api/courses/[^/]+/sections$")) {
                return true;
            }
        }

        for (CompiledPublicRoute route : publicRoutes) {
            boolean methodMatches = route.method() == null
                    || "*".equals(route.method())
                    || route.method().equals(methodName);
            if (methodMatches && route.pattern().matches(path)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 30;
    }

    private record CompiledPublicRoute(String method, PathPattern pattern) {
    }
}
