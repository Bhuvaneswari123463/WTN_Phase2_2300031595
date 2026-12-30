package com.learnsphere.course.dto.response;

import com.learnsphere.course.entity.CourseDifficulty;
import com.learnsphere.course.entity.CourseStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CourseResponse(
        String id,
        String title,
        String slug,
        String description,
        String instructorId,
        String instructorName,
        CategoryResponse category,
        CourseDifficulty difficulty,
        String language,
        String thumbnailUrl,
        int estimatedDurationMinutes,
        CourseStatus status,
        String moderationNote,
        BigDecimal averageRating,
        int ratingCount,
        int sectionCount,
        List<String> learningOutcomes,
        List<String> prerequisites,
        List<SectionResponse> sections,
        Instant publishedAt,
        Instant archivedAt,
        Instant createdAt,
        Instant updatedAt
) {
}
