package com.learnsphere.gateway.security;

public record JwtClaims(
        String userId,
        String email,
        String role,
        String status
) {
}
