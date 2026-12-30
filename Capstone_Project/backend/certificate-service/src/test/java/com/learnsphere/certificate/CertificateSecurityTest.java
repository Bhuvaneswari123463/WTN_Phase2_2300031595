package com.learnsphere.certificate;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learnsphere.certificate.controller.CertificateController;
import com.learnsphere.certificate.dto.CertificateDtos.PublicVerificationResponse;
import com.learnsphere.certificate.security.JwtAuthenticationFilter;
import com.learnsphere.certificate.security.SecurityConfig;
import com.learnsphere.certificate.service.CertificateService;
import com.learnsphere.certificate.service.CertificateStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = CertificateController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "learnsphere.security.jwt.secret=dGhpc2lzYXRlc3RzZWNyZXRrZXlmb3JsZWFybnNwaGVyZWp3dGF1dGgyNTY=",
        "learnsphere.security.jwt.issuer=learnsphere-auth",
        "learnsphere.security.jwt.audience=learnsphere-api"
})
class CertificateSecurityTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean CertificateService certificateService;
    @MockitoBean CertificateStorageService storageService;

    @Test
    void publicVerifyAllowsAnonymousAndPrivateRoutesRequireAuth() throws Exception {
        when(certificateService.verifyPublic("ABC"))
                .thenReturn(new PublicVerificationResponse(false, "INVALID", null, null, null, null, null, null, null, null, null, "Not found"));
        mockMvc.perform(get("/api/certificates/verify/ABC")).andExpect(status().isOk());
        mockMvc.perform(get("/api/certificates/my-certificates")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "stu-1", roles = "STUDENT")
    void studentCannotAccessAdminOrRevokeCertificates() throws Exception {
        mockMvc.perform(get("/api/certificates/admin")).andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/certificates/admin/c1/revoke")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"unauthorized attempt\"}"))
                .andExpect(status().isForbidden());
    }
}
