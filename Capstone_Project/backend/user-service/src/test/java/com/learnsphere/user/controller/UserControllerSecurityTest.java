package com.learnsphere.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learnsphere.user.dto.response.PageResponse;
import com.learnsphere.user.dto.response.PublicInstructorResponse;
import com.learnsphere.user.dto.response.UserProfileResponse;
import com.learnsphere.user.entity.ApprovalStatus;
import com.learnsphere.user.security.InternalServiceKeyFilter;
import com.learnsphere.user.security.JwtAuthenticationFilter;
import com.learnsphere.user.security.SecurityConfig;
import com.learnsphere.user.service.UserProvisioningService;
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

@WebMvcTest(controllers = {UserController.class, AdminUserController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, InternalServiceKeyFilter.class})
class UserControllerSecurityTest {

    private static final byte[] KEY_BYTES = randomKey();
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(KEY_BYTES);
    private static final SecretKey SIGNING_KEY = Keys.hmacShaKeyFor(KEY_BYTES);

    @Autowired private MockMvc mockMvc;
    @MockitoBean private UserProvisioningService userService;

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
        registry.add("learnsphere.security.internal-service-key", () -> "test-internal-key-min-16-chars");
    }

    @Test
    void allowsPublicInstructorProfileWithoutAuth() throws Exception {
        when(userService.getPublicInstructorProfile("inst-1")).thenReturn(
                new PublicInstructorResponse("inst-1", "Dr. Ada", "AI Prof", "Bio", null, null, null,
                        "ML", "PhD", 12, ApprovalStatus.APPROVED));

        mockMvc.perform(get("/api/users/instructors/inst-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Dr. Ada"))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void updateMyProfileAlwaysUsesAuthenticatedJwtSubjectNotBodyOrHeaders() throws Exception {
        String jwt = token("owner-uuid", "STUDENT");
        when(userService.updateMyProfile(eq("owner-uuid"), any())).thenReturn(sampleProfile("owner-uuid", "STUDENT"));

        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                        .header("X-User-Id", "victim-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"victim-uuid\",\"fullName\":\"Owner Name\",\"education\":\"MS CS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("owner-uuid"));

        verify(userService).updateMyProfile(eq("owner-uuid"), any());
    }

    @Test
    void forbidsStudentAndAllowsAdminOnAdminUserEndpoints() throws Exception {
        mockMvc.perform(get("/api/users/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("s-1", "STUDENT")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        when(userService.listUsersForAdmin(any(), any(), any(), any(), anyInt(), anyInt(), anyString()))
                .thenReturn(new PageResponse<>(List.of(sampleProfile("s-1", "STUDENT")), 0, 20, 1, 1, true, true, "createdAt: DESC"));

        mockMvc.perform(get("/api/users/admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("a-1", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].userId").value("s-1"));
    }

    @Test
    void rejectsUnauthenticatedAccessToMe() throws Exception {
        mockMvc.perform(get("/api/users/me").header("X-User-Id", "spoof"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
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

    private UserProfileResponse sampleProfile(String id, String role) {
        return new UserProfileResponse(
                id, id + "@test.com", "Owner Name", null, role, "ACTIVE", false,
                null, null, null, null, null, "UTC", true, null, null, Instant.now(), Instant.now());
    }
}
