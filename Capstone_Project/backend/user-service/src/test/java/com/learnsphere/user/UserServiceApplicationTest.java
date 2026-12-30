package com.learnsphere.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.user.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

class UserServiceApplicationTest {

    @Test
    void applicationAndSecurityConfigurationPresent() {
        assertThat(UserServiceApplication.class.isAnnotationPresent(SpringBootApplication.class)).isTrue();
        assertThat(UserServiceApplication.class.isAnnotationPresent(EnableFeignClients.class)).isTrue();
        assertThat(SecurityConfig.class.isAnnotationPresent(EnableMethodSecurity.class)).isTrue();
    }
}