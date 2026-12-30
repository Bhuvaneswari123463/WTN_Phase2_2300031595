package com.learnsphere.auth.client;

import com.learnsphere.auth.config.AuthProperties;
import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class FeignInternalKeyConfig {

    @Bean
    public RequestInterceptor internalKeyRequestInterceptor(AuthProperties props) {
        return template -> {
            if (template.url() != null && template.url().startsWith("/internal/")) {
                if (StringUtils.hasText(props.getInternalServiceKey())) {
                    template.header("X-Internal-Service-Key", props.getInternalServiceKey().trim());
                }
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
