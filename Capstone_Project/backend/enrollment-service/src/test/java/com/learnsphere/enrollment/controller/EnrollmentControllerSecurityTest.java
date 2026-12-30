package com.learnsphere.enrollment.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseReviewsPageResponse;
import com.learnsphere.enrollment.dto.response.PageResponse;
import com.learnsphere.enrollment.security.InternalServiceKeyFilter;
import com.learnsphere.enrollment.security.JwtAuthenticationFilter;
import com.learnsphere.enrollment.security.SecurityConfig;
import com.learnsphere.enrollment.service.EnrollmentService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {EnrollmentController.class, ReviewController.class, InternalEnrollmentController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, InternalServiceKeyFilter.class})
class EnrollmentControllerSecurityTest {

    private static final byte[] KEY_BYTES = randomKey();
    private static final String SECRET_B64 = Base64.getEncoder().encodeToString(KEY_BYTES);
    private static final SecretKey SIGNING_KEY = Keys.hmacShaKeyFor(KEY_BYTES);
    private static final String INTERNAL_KEY = "test-internal-key-min-16-chars";

    @Autowired private MockMvc mockMvc;
    @MockitoBean private EnrollmentService enrollmentService;

    private static byte[] randomKey() {
        byte[] b = new byte[32];
        new SecureRandom().nextBytes(b);
        return b;
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("learnsphere.security.jwt.secret", () -> SECRET_B64);
        r.add("learnsphere.security.jwt.issuer", () -> "learnsphere-auth");
        r.add("learnsphere.security.jwt.audience", () -> "learnsphere-api");
        r.add("learnsphere.security.internal-service-key", () -> INTERNAL_KEY);
    }

    private String token(String userId, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer("learnsphere-auth")
                .audience().add("learnsphere-api").and()
                .subject(userId)
                .claim("role", role)
                .claim("status", "ACTIVE")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(SIGNING_KEY)
                .compact();
    }

    @Test
    void unauthenticatedEnrollmentRejectedWith401() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":\"c-1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void publicReviewsEndpointAccessibleWithoutToken() throws Exception {
        when(enrollmentService.listCourseReviews(eq("c-1"), any(), anyInt(), anyInt(), any()))
                .thenReturn(new CourseReviewsPageResponse(
                        "c-1", BigDecimal.ZERO, 0L, Map.of(),
                        new PageResponse<>(List.of(), 0, 10, 0L, 0, true, true, "createdAt: DESC")));

        mockMvc.perform(get("/api/enrollments/courses/c-1/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseId").value("c-1"));
    }

    @Test
    void studentForbiddenFromAdminAndInstructorCannotEnroll() throws Exception {
        mockMvc.perform(get("/api/enrollments/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("stu-1", "STUDENT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("inst-1", "INSTRUCTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":\"c-1\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/enrollments/course/c-1/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("stu-1", "STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidRatingRejectedWith400() throws Exception {
        mockMvc.perform(post("/api/enrollments/courses/c-1/reviews")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("stu-1", "STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":6,\"comment\":\"Too high\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void internalEndpointRequiresValidInternalServiceKey() throws Exception {
        mockMvc.perform(get("/internal/enrollments/check")
                        .param("studentId", "stu-1")
                        .param("courseId", "c-1"))
                .andExpect(status().isForbidden());

        when(enrollmentService.internalCheckEnrollment("stu-1", "c-1"))
                .thenReturn(Map.of("enrolled", true, "enrollmentId", "e-1", "status", "ACTIVE"));

        mockMvc.perform(get("/internal/enrollments/check")
                        .header(InternalServiceKeyFilter.INTERNAL_KEY_HEADER, INTERNAL_KEY)
                        .param("studentId", "stu-1")
                        .param("courseId", "c-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrolled").value(true));
    }
}
