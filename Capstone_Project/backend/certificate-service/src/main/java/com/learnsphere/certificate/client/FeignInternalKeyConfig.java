package com.learnsphere.certificate.client;

import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class FeignInternalKeyConfig {

    @Bean
    public RequestInterceptor internalKeyInterceptor(
            @Value("${learnsphere.security.internal-service-key:}") String internalKey) {
        return template -> {
            if (template.url() != null && template.url().startsWith("/internal/") && StringUtils.hasText(internalKey)) {
                template.header("X-Internal-Service-Key", internalKey.trim());
            }
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                HttpServletRequest req = attrs.getRequest();
                String corr = req.getHeader("X-Correlation-Id");
                if (StringUtils.hasText(corr)) {
                    template.header("X-Correlation-Id", corr);
                }
            }
        };
    }
}
