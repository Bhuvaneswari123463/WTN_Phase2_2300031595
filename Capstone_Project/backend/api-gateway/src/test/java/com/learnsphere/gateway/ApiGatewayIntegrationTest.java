package com.learnsphere.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.gateway.filter.CorrelationIdWebFilter;
import com.learnsphere.gateway.filter.InternalPathAndHeaderSanitizationWebFilter;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "eureka.client.enabled=false",
                "learnsphere.security.jwt.enabled=true"
        }
)
class ApiGatewayIntegrationTest {

    private static final byte[] TEST_KEY_BYTES = generateKeyBytes();
    private static final String TEST_SECRET_BASE64 = Base64.getEncoder().encodeToString(TEST_KEY_BYTES);
    private static final SecretKey TEST_SIGNING_KEY = Keys.hmacShaKeyFor(TEST_KEY_BYTES);

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private RouteLocator routeLocator;

    @Autowired
    private InternalPathAndHeaderSanitizationWebFilter sanitizationFilter;

    private static byte[] generateKeyBytes() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }

    @DynamicPropertySource
    static void registerJwtSecret(DynamicPropertyRegistry registry) {
        registry.add("learnsphere.security.jwt.secret", () -> TEST_SECRET_BASE64);
    }

    @Test
    void registersAllSevenLoadBalancedServiceRoutes() {
        List<Route> routes = routeLocator.getRoutes().collectList().block();
        assertThat(routes).isNotNull();
        Map<String, String> routeUris = routes.stream()
                .collect(java.util.stream.Collectors.toMap(Route::getId, r -> r.getUri().toString()));

        assertThat(routeUris).containsEntry("auth-service", "lb://auth-service");
        assertThat(routeUris).containsEntry("user-admin-approval-to-auth", "lb://auth-service");
        assertThat(routeUris).containsEntry("user-admin-status-to-auth", "lb://auth-service");
        assertThat(routeUris).containsEntry("user-service", "lb://user-service");
        assertThat(routeUris).containsEntry("course-service", "lb://course-service");
        assertThat(routeUris).containsEntry("enrollment-service", "lb://enrollment-service");
        assertThat(routeUris).containsEntry("content-service", "lb://content-service");
        assertThat(routeUris).containsEntry("assessment-service", "lb://assessment-service");
        assertThat(routeUris).containsEntry("certificate-service", "lb://certificate-service");
    }

    @Test
    void actuatorHealthReturnsUpWithCorrelationId() {
        webTestClient.get()
                .uri("/actuator/health")
                .header(CorrelationIdWebFilter.CORRELATION_ID_HEADER, "test-corr-123456")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(CorrelationIdWebFilter.CORRELATION_ID_HEADER, "test-corr-123456")
                .expectBody(String.class)
                .value(body -> assertThat(body).contains("\"status\":\"UP\""));
    }

    @Test
    void blocksInternalEndpointsWithStandardizedForbiddenResponse() {
        for (String path : List.of("/internal/users/1", "/api/auth/internal/sync", "/api/users/internal")) {
            webTestClient.get()
                    .uri(path)
                    .exchange()
                    .expectStatus().isForbidden()
                    .expectHeader().exists(CorrelationIdWebFilter.CORRELATION_ID_HEADER)
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(403)
                    .jsonPath("$.code").isEqualTo("FORBIDDEN")
                    .jsonPath("$.path").isEqualTo(path)
                    .jsonPath("$.correlationId").isNotEmpty();
        }
    }

    @Test
    void stripsSpoofedIdentityAndInternalHeaders() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/courses")
                .header("X-Internal-Service-Key", "spoofed-key")
                .header("X-User-Id", "spoofed-id")
                .header("X-User-Role", "ADMIN")
                .header("X-User-Email", "spoof@evil.test")
                .header("X-User-Status", "ACTIVE")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicReference<HttpHeaders> seenHeaders = new AtomicReference<>();
        WebFilterChain chain = mutated -> {
            seenHeaders.set(mutated.getRequest().getHeaders());
            return Mono.empty();
        };

        sanitizationFilter.filter(exchange, chain).block();

        assertThat(seenHeaders.get()).isNotNull();
        for (String header : InternalPathAndHeaderSanitizationWebFilter.STRIPPED_IDENTITY_HEADERS) {
            assertThat(seenHeaders.get().containsKey(header)).isFalse();
        }
    }

    @Test
    void rejectsProtectedEndpointsWithoutBearerToken() {
        webTestClient.get()
                .uri("/api/users/me")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.code").isEqualTo("UNAUTHORIZED")
                .jsonPath("$.correlationId").isNotEmpty();

        webTestClient.get()
                .uri("/api/courses/instructor/me")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("UNAUTHORIZED");

        webTestClient.get()
                .uri("/api/courses/admin")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("UNAUTHORIZED");

        webTestClient.get()
                .uri("/api/enrollments/my-courses")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("UNAUTHORIZED");

        webTestClient.get()
                .uri("/api/enrollments/admin")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("UNAUTHORIZED");
    }

    @Test
    void rejectsExpiredBearerTokenWithTokenExpiredCode() {
        Instant now = Instant.now();
        String expired = Jwts.builder()
                .issuer("learnsphere-auth")
                .audience().add("learnsphere-api").and()
                .subject("user-1")
                .claim("role", "STUDENT")
                .claim("status", "ACTIVE")
                .issuedAt(Date.from(now.minusSeconds(600)))
                .expiration(Date.from(now.minusSeconds(30)))
                .signWith(TEST_SIGNING_KEY)
                .compact();

        webTestClient.get()
                .uri("/api/users/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expired)
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("TOKEN_EXPIRED");
    }

    @Test
    void validTokenAndPublicRouteReachLoadBalancerAndReturn503WhenServiceDown() {
        Instant now = Instant.now();
        String valid = Jwts.builder()
                .issuer("learnsphere-auth")
                .audience().add("learnsphere-api").and()
                .subject("user-1")
                .claim("email", "s@learnsphere.test")
                .claim("role", "STUDENT")
                .claim("status", "ACTIVE")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(TEST_SIGNING_KEY)
                .compact();

        webTestClient.get()
                .uri("/api/users/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + valid)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody()
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.code").isEqualTo("SERVICE_UNAVAILABLE")
                .jsonPath("$.message").isEqualTo("Target microservice 'user-service' is currently unavailable in service registry")
                .jsonPath("$.correlationId").isNotEmpty();

        webTestClient.post()
                .uri("/api/auth/login")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody()
                .jsonPath("$.code").isEqualTo("SERVICE_UNAVAILABLE")
                .jsonPath("$.message").isEqualTo("Target microservice 'auth-service' is currently unavailable in service registry");

        webTestClient.post()
                .uri("/api/auth/forgot-password")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody()
                .jsonPath("$.code").isEqualTo("SERVICE_UNAVAILABLE");

        webTestClient.post()
                .uri("/api/auth/reset-password")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody()
                .jsonPath("$.code").isEqualTo("SERVICE_UNAVAILABLE");

        webTestClient.get()
                .uri("/api/courses/java-programming-fundamentals")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody()
                .jsonPath("$.code").isEqualTo("SERVICE_UNAVAILABLE");

        webTestClient.get()
                .uri("/api/enrollments/courses/course-1/reviews")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody()
                .jsonPath("$.code").isEqualTo("SERVICE_UNAVAILABLE")
                .jsonPath("$.message").isEqualTo("Target microservice 'enrollment-service' is currently unavailable in service registry");
    }

    @Test
    void corsPreflightAllowsConfiguredFrontendOrigin() {
        webTestClient.options()
                .uri("/api/courses")
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization,X-Correlation-Id,X-CSRF-Token")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173")
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true");
    }
}
