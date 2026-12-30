package com.learnsphere.course;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.course.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

class CourseServiceApplicationTest {

    @Test
    void applicationAndSecurityConfigurationPresent() {
        assertThat(CourseServiceApplication.class.isAnnotationPresent(SpringBootApplication.class)).isTrue();
        assertThat(CourseServiceApplication.class.isAnnotationPresent(EnableFeignClients.class)).isTrue();
        assertThat(SecurityConfig.class.isAnnotationPresent(EnableMethodSecurity.class)).isTrue();
    }
}