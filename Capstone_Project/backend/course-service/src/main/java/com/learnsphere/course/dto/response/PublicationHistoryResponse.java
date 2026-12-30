package com.learnsphere.course.dto.response;

import com.learnsphere.course.entity.CourseStatus;
import java.time.Instant;

public record PublicationHistoryResponse(
        String id,
        String courseId,
        CourseStatus fromStatus,
        CourseStatus toStatus,
        String actorId,
        String actorRole,
        String note,
        Instant createdAt
) {
}
