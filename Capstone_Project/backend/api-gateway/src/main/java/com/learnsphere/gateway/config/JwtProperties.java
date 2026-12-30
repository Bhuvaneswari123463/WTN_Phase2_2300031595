package com.learnsphere.gateway.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "learnsphere.security.jwt")
public class JwtProperties {

    private boolean enabled = true;
    private String secret = "";
    private String issuer = "learnsphere-auth";
    private String audience = "learnsphere-api";
    private List<PublicRoute> publicRoutes = new ArrayList<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getAudience() {
        return audience;
    }

    public void setAudience(String audience) {
        this.audience = audience;
    }

    public List<PublicRoute> getPublicRoutes() {
        return publicRoutes;
    }

    public void setPublicRoutes(List<PublicRoute> publicRoutes) {
        this.publicRoutes = publicRoutes;
    }

    public static class PublicRoute {
        private String method;
        private String pattern;

        public PublicRoute() {
        }

        public PublicRoute(String method, String pattern) {
            this.method = method;
            this.pattern = pattern;
        }

        public String getMethod() {
            return method;
        }

        public void setMethod(String method) {
            this.method = method;
        }

        public String getPattern() {
            return pattern;
        }

        public void setPattern(String pattern) {
            this.pattern = pattern;
        }
    }
}
