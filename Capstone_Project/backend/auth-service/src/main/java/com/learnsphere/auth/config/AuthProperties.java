package com.learnsphere.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "learnsphere.auth")
public class AuthProperties {

    private String jwtSecret = "";
    private String jwtIssuer = "learnsphere-auth";
    private String jwtAudience = "learnsphere-api";
    private long accessExpirationSeconds = 900L;
    private long refreshExpirationSeconds = 604800L;
    private long passwordResetExpirationSeconds = 1800L;
    private boolean cookieSecure = false;
    private String cookieSameSite = "Lax";
    private String frontendBaseUrl = "http://localhost:5173";
    private String mailFrom = "no-reply@learnsphere.local";
    private String internalServiceKey = "";
    private String adminBootstrapEmail = "";
    private String adminBootstrapPassword = "";
    private String adminBootstrapName = "Platform Administrator";
    private boolean instructorAutoApprove = false;

    public String getJwtSecret() { return jwtSecret; }
    public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
    public String getJwtIssuer() { return jwtIssuer; }
    public void setJwtIssuer(String jwtIssuer) { this.jwtIssuer = jwtIssuer; }
    public String getJwtAudience() { return jwtAudience; }
    public void setJwtAudience(String jwtAudience) { this.jwtAudience = jwtAudience; }
    public long getAccessExpirationSeconds() { return accessExpirationSeconds; }
    public void setAccessExpirationSeconds(long accessExpirationSeconds) { this.accessExpirationSeconds = accessExpirationSeconds; }
    public long getRefreshExpirationSeconds() { return refreshExpirationSeconds; }
    public void setRefreshExpirationSeconds(long refreshExpirationSeconds) { this.refreshExpirationSeconds = refreshExpirationSeconds; }
    public long getPasswordResetExpirationSeconds() { return passwordResetExpirationSeconds; }
    public void setPasswordResetExpirationSeconds(long passwordResetExpirationSeconds) { this.passwordResetExpirationSeconds = passwordResetExpirationSeconds; }
    public boolean isCookieSecure() { return cookieSecure; }
    public void setCookieSecure(boolean cookieSecure) { this.cookieSecure = cookieSecure; }
    public String getCookieSameSite() { return cookieSameSite; }
    public void setCookieSameSite(String cookieSameSite) { this.cookieSameSite = cookieSameSite; }
    public String getFrontendBaseUrl() { return frontendBaseUrl; }
    public void setFrontendBaseUrl(String frontendBaseUrl) { this.frontendBaseUrl = frontendBaseUrl; }
    public String getMailFrom() { return mailFrom; }
    public void setMailFrom(String mailFrom) { this.mailFrom = mailFrom; }
    public String getInternalServiceKey() { return internalServiceKey; }
    public void setInternalServiceKey(String internalServiceKey) { this.internalServiceKey = internalServiceKey; }
    public String getAdminBootstrapEmail() { return adminBootstrapEmail; }
    public void setAdminBootstrapEmail(String adminBootstrapEmail) { this.adminBootstrapEmail = adminBootstrapEmail; }
    public String getAdminBootstrapPassword() { return adminBootstrapPassword; }
    public void setAdminBootstrapPassword(String adminBootstrapPassword) { this.adminBootstrapPassword = adminBootstrapPassword; }
    public String getAdminBootstrapName() { return adminBootstrapName; }
    public void setAdminBootstrapName(String adminBootstrapName) { this.adminBootstrapName = adminBootstrapName; }
    public boolean isInstructorAutoApprove() { return instructorAutoApprove; }
    public void setInstructorAutoApprove(boolean instructorAutoApprove) { this.instructorAutoApprove = instructorAutoApprove; }
}
