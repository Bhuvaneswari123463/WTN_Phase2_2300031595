package com.learnsphere.enrollment.dto.request;

import jakarta.validation.constraints.NotNull;

public record LessonProgressRequest(
        @NotNull(message = "Completed flag is required")
        Boolean completed
) {
}
