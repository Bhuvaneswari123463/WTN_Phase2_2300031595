package com.learnsphere.content;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.content.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

class ContentServiceApplicationTest {

    @Test
    void applicationAndSecurityConfigurationPresent() {
        assertThat(ContentServiceApplication.class.isAnnotationPresent(SpringBootApplication.class)).isTrue();
        assertThat(ContentServiceApplication.class.isAnnotationPresent(EnableFeignClients.class)).isTrue();
        assertThat(SecurityConfig.class.isAnnotationPresent(EnableMethodSecurity.class)).isTrue();
    }
}