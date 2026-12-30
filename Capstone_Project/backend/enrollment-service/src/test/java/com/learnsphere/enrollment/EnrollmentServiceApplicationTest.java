package com.learnsphere.enrollment;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.enrollment.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

class EnrollmentServiceApplicationTest {

    @Test
    void applicationAndSecurityConfigurationPresent() {
        assertThat(EnrollmentServiceApplication.class.isAnnotationPresent(SpringBootApplication.class)).isTrue();
        assertThat(EnrollmentServiceApplication.class.isAnnotationPresent(EnableFeignClients.class)).isTrue();
        assertThat(SecurityConfig.class.isAnnotationPresent(EnableMethodSecurity.class)).isTrue();
    }
}