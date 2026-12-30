package com.learnsphere.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.auth.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

class AuthServiceApplicationTest {

    @Test
    void applicationAndSecurityConfigurationPresent() {
        assertThat(AuthServiceApplication.class.isAnnotationPresent(SpringBootApplication.class)).isTrue();
        assertThat(AuthServiceApplication.class.isAnnotationPresent(EnableFeignClients.class)).isTrue();
        assertThat(SecurityConfig.class.isAnnotationPresent(EnableMethodSecurity.class)).isTrue();
    }
}