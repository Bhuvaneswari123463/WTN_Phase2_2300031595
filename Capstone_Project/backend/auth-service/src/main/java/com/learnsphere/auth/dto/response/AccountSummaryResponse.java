package com.learnsphere.auth.dto.response;

import com.learnsphere.auth.entity.AccountStatus;
import com.learnsphere.auth.entity.Role;
import java.time.Instant;

public record AccountSummaryResponse(
        String id,
        String email,
        String fullName,
        Role role,
        AccountStatus status,
        boolean instructorApproved,
        boolean profileProvisioned,
        Instant lastLoginAt,
        Instant createdAt
) {
}
