package com.learnsphere.course.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learnsphere.course.dto.response.InternalCourseSummaryResponse;
import com.learnsphere.course.dto.response.PageResponse;
import com.learnsphere.course.entity.CourseStatus;
import com.learnsphere.course.security.InternalServiceKeyFilter;
import com.learnsphere.course.security.JwtAuthenticationFilter;
import com.learnsphere.course.security.SecurityConfig;
import com.learnsphere.course.service.CourseService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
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

@WebMvcTest(controllers = {CourseController.class, CategoryController.class, AdminCourseController.class, InternalCourseController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, InternalServiceKeyFilter.class})
class CourseControllerSecurityTest {

    private static final byte[] KEY_BYTES = randomKey();
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(KEY_BYTES);
    private static final SecretKey SIGNING_KEY = Keys.hmacShaKeyFor(KEY_BYTES);
    private static final String INTERNAL_KEY = "test-internal-key-min-16-chars";

    @Autowired private MockMvc mockMvc;
    @MockitoBean private CourseService courseService;

    private static byte[] randomKey() {
        byte[] b = new byte[32];
        new SecureRandom().nextBytes(b);
        return b;
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("learnsphere.security.jwt.secret", () -> TEST_SECRET);
        registry.add("learnsphere.security.jwt.issuer", () -> "learnsphere-auth");
        registry.add("learnsphere.security.jwt.audience", () -> "learnsphere-api");
        registry.add("learnsphere.security.internal-service-key", () -> INTERNAL_KEY);
    }

    @Test
    void allowsPublicCatalogAndCategoriesWithoutAuth() throws Exception {
        when(courseService.searchPublicCatalog(any(), any(), any(), any(), anyInt(), anyInt(), anyString()))
                .thenReturn(new PageResponse<>(List.of(), 0, 12, 0, 0, true, true, "publishedAt: DESC"));
        when(courseService.listCategories(false, false)).thenReturn(List.of());

        mockMvc.perform(get("/api/courses")).andExpect(status().isOk());
        mockMvc.perform(get("/api/courses/categories")).andExpect(status().isOk());
    }

    @Test
    void enforcesAdminRoleOnAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/courses/admin")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/courses/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("s-1", "STUDENT")))
                .andExpect(status().isForbidden());

        when(courseService.listAdminCourses(any(), any(), any(), any(), anyInt(), anyInt(), anyString()))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true, true, "updatedAt: DESC"));
        mockMvc.perform(get("/api/courses/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("a-1", "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void forbidsStudentCreatingCourseAndValidatesRequestBody() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("s-1", "STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Java\",\"description\":\"Twenty+ characters long course description\",\"categoryId\":\"c\",\"difficulty\":\"BEGINNER\",\"language\":\"English\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("i-1", "INSTRUCTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"A\",\"description\":\"short\",\"categoryId\":\"\",\"language\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void guardsInternalCourseEndpointsWithInternalKey() throws Exception {
        mockMvc.perform(get("/internal/courses/c-1/summary")).andExpect(status().isForbidden());

        when(courseService.getInternalSummary("c-1")).thenReturn(
                new InternalCourseSummaryResponse(true, "c-1", "Java", "java", "i-1", "Ada", null, CourseStatus.PUBLISHED, 2, 90));
        mockMvc.perform(get("/internal/courses/c-1/summary")
                        .header(InternalServiceKeyFilter.INTERNAL_KEY_HEADER, INTERNAL_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exists").value(true));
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
}
