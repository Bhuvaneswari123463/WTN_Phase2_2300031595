package com.learnsphere.certificate;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.certificate.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

class CertificateServiceApplicationTest {

    @Test
    void applicationAndSecurityConfigurationPresent() {
        assertThat(CertificateServiceApplication.class.isAnnotationPresent(SpringBootApplication.class)).isTrue();
        assertThat(CertificateServiceApplication.class.isAnnotationPresent(EnableFeignClients.class)).isTrue();
        assertThat(SecurityConfig.class.isAnnotationPresent(EnableMethodSecurity.class)).isTrue();
    }
}