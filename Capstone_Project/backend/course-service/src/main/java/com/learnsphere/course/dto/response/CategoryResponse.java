package com.learnsphere.course.dto.response;

import java.time.Instant;

public record CategoryResponse(
        String id,
        String name,
        String slug,
        String description,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
