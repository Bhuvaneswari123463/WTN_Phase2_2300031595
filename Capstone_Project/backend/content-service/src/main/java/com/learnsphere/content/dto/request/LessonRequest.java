package com.learnsphere.content.dto.request;

import com.learnsphere.content.entity.LessonType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LessonRequest(
        @NotBlank(message = "Course ID is required") String courseId,
        @NotBlank(message = "Section ID is required") String sectionId,
        @NotBlank(message = "Title is required") @Size(max = 180) String title,
        @Size(max = 1000) String description,
        @NotNull(message = "Lesson type is required") LessonType lessonType,
        String textContent,
        @Min(value = 0, message = "Duration cannot be negative") Integer videoDurationSeconds,
        Boolean requiredForCompletion,
        Boolean previewEnabled
) {
}
