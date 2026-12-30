package com.learnsphere.content.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learnsphere.content.security.JwtAuthenticationFilter;
import com.learnsphere.content.security.SecurityConfig;
import com.learnsphere.content.service.ContentService;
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

@WebMvcTest(controllers = ContentController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class ContentControllerSecurityTest {

    private static final byte[] KEY_BYTES = randomKey();
    private static final String SECRET_B64 = Base64.getEncoder().encodeToString(KEY_BYTES);
    private static final SecretKey SIGNING_KEY = Keys.hmacShaKeyFor(KEY_BYTES);

    @Autowired private MockMvc mockMvc;
    @MockitoBean private ContentService contentService;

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
    }

    private String token(String userId, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer("learnsphere-auth").audience().add("learnsphere-api").and()
                .subject(userId).claim("role", role).claim("status", "ACTIVE")
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(300)))
                .signWith(SIGNING_KEY).compact();
    }

    @Test
    void guardsLessonCreationAndAllowsPublicOutline() throws Exception {
        mockMvc.perform(post("/api/content/lessons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":\"c-1\",\"sectionId\":\"s-1\",\"title\":\"T\",\"lessonType\":\"TEXT\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/content/lessons")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("stu-1", "STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":\"c-1\",\"sectionId\":\"s-1\",\"title\":\"T\",\"lessonType\":\"TEXT\"}"))
                .andExpect(status().isForbidden());

        when(contentService.listPublicCourseOutline("c-1")).thenReturn(List.of());
        mockMvc.perform(get("/api/content/public/courses/c-1/outline")).andExpect(status().isOk());
    }

    @Test
    void parsesValidAndInvalidByteRanges() {
        assertThat(ContentController.parseByteRange("bytes=0-99", 1000)).containsExactly(0L, 99L);
        assertThat(ContentController.parseByteRange("bytes=500-", 1000)).containsExactly(500L, 999L);
        assertThat(ContentController.parseByteRange("bytes=-100", 1000)).containsExactly(900L, 999L);
        assertThat(ContentController.parseByteRange("bytes=1500-2000", 1000)).isNull();
        assertThat(ContentController.parseByteRange("bytes=200-100", 1000)).isNull();
    }
}
