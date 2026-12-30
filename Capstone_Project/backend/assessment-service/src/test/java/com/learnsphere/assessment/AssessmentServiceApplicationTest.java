package com.learnsphere.assessment;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.assessment.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

class AssessmentServiceApplicationTest {

    @Test
    void applicationAndSecurityConfigurationPresent() {
        assertThat(AssessmentServiceApplication.class.isAnnotationPresent(SpringBootApplication.class)).isTrue();
        assertThat(AssessmentServiceApplication.class.isAnnotationPresent(EnableFeignClients.class)).isTrue();
        assertThat(SecurityConfig.class.isAnnotationPresent(EnableMethodSecurity.class)).isTrue();
    }
}