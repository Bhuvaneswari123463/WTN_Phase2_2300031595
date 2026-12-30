package com.learnsphere.course.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateContentReadinessRequest(
        @Min(value = 0, message = "Published lesson count must be >= 0")
        int publishedLessonCount,
        @Min(value = 0, message = "Required lesson count must be >= 0")
        int requiredLessonCount,
        boolean contentReady,
        @Size(max = 500, message = "Thumbnail URL must not exceed 500 characters")
        String thumbnailUrl
) {
}
