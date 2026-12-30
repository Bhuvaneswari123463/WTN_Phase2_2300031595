package com.learnsphere.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learnsphere.auth.config.AuthProperties;
import com.learnsphere.auth.dto.response.AccountSummaryResponse;
import com.learnsphere.auth.dto.response.PageResponse;
import com.learnsphere.auth.entity.Account;
import com.learnsphere.auth.entity.AccountStatus;
import com.learnsphere.auth.entity.Role;
import com.learnsphere.auth.security.CookieService;
import com.learnsphere.auth.security.JwtAuthenticationFilter;
import com.learnsphere.auth.security.JwtTokenService;
import com.learnsphere.auth.security.SecurityConfig;
import com.learnsphere.auth.service.AuthService;
import jakarta.servlet.http.Cookie;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {AuthController.class, AdminAccountController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class, CookieService.class})
@EnableConfigurationProperties(AuthProperties.class)
class AuthControllerSecurityTest {

    private static final String TEST_SECRET = generateSecret();

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService jwtTokenService;
    @MockitoBean private AuthService authService;

    private static String generateSecret() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("learnsphere.auth.jwt-secret", () -> TEST_SECRET);
        registry.add("learnsphere.auth.jwt-issuer", () -> "learnsphere-auth");
        registry.add("learnsphere.auth.jwt-audience", () -> "learnsphere-api");
    }

    @Test
    void rejectsMeWithoutJwtEvenWithSpoofedIdentityHeaders() throws Exception {
        mockMvc.perform(get("/api/auth/me")
                        .header("X-User-Id", "spoofed-id")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void rejectsStudentAccessingAdminEndpoints() throws Exception {
        String studentJwt = jwtFor("student-1", Role.STUDENT);
        mockMvc.perform(get("/api/auth/admin/accounts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentJwt))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void allowsAdminAccessingAdminEndpoints() throws Exception {
        String adminJwt = jwtFor("admin-1", Role.ADMIN);
        AccountSummaryResponse item = new AccountSummaryResponse(
                "student-1", "s@test.com", "Student", Role.STUDENT, AccountStatus.ACTIVE,
                false, true, null, Instant.now());
        when(authService.listAccounts(any(), any(), any(), anyInt(), anyInt(), anyString()))
                .thenReturn(new PageResponse<>(List.of(item), 0, 20, 1, 1, true, true, "createdAt: DESC"));

        mockMvc.perform(get("/api/auth/admin/accounts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("s@test.com"));
    }

    @Test
    void rejectsWeakPasswordRegistrationWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"A\",\"email\":\"bad\",\"password\":\"weak\",\"role\":\"STUDENT\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void rejectsCookieRefreshWhenCsrfTokenMissing() throws Exception {
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie(CookieService.REFRESH_COOKIE_NAME, "some-refresh-cookie"))
                        .cookie(new Cookie(CookieService.CSRF_COOKIE_NAME, "expected-csrf")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    private String jwtFor(String id, Role role) {
        Account a = new Account();
        a.setId(id);
        a.setEmail(id + "@test.com");
        a.setRole(role);
        a.setStatus(AccountStatus.ACTIVE);
        return jwtTokenService.generateAccessToken(a);
    }
}
