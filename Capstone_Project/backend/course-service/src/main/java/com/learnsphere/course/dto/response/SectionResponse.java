package com.learnsphere.course.dto.response;

import java.time.Instant;

public record SectionResponse(
        String id,
        String courseId,
        String title,
        String description,
        int position,
        int estimatedDurationMinutes,
        Instant createdAt,
        Instant updatedAt
) {
}
