package com.learnsphere.course.dto.request;

import com.learnsphere.course.entity.CourseStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ModerateCourseRequest(
        @NotNull(message = "Target status is required")
        CourseStatus status,

        @Size(max = 500)
        String note
) {
}
