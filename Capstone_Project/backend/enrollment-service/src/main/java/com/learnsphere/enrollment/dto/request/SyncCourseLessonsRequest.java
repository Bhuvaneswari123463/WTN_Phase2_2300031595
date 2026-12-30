package com.learnsphere.enrollment.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record SyncCourseLessonsRequest(
        @NotNull List<@Valid LessonEntry> lessons
) {
    public record LessonEntry(
            @NotBlank String lessonId,
            boolean requiredForCompletion,
            boolean published
    ) {
    }
}
