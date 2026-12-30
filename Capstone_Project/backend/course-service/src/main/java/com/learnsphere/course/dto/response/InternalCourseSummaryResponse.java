package com.learnsphere.course.dto.response;

import com.learnsphere.course.entity.CourseStatus;

public record InternalCourseSummaryResponse(
        boolean exists,
        String id,
        String title,
        String slug,
        String instructorId,
        String instructorName,
        String thumbnailUrl,
        CourseStatus status,
        int sectionCount,
        int estimatedDurationMinutes
) {
}
