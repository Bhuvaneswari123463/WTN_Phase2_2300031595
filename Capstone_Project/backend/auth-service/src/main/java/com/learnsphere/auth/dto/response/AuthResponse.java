package com.learnsphere.auth.dto.response;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        AccountSummaryResponse user
) {
}
