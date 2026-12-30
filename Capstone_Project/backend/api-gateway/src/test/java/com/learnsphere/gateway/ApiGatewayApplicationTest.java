package com.learnsphere.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.learnsphere.gateway.config.GatewaySecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;

class ApiGatewayApplicationTest {

    @Test
    void gatewaySecurityUsesWebFluxSecurity() {
        assertThat(GatewaySecurityConfig.class.isAnnotationPresent(EnableWebFluxSecurity.class))
                .isTrue();
    }
}