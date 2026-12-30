package com.learnsphere.auth.dto.request;

import jakarta.validation.constraints.Size;

public record RefreshRequest(
        @Size(max = 512) String refreshToken
) {
}
