package com.learnsphere.course.dto.request;

import com.learnsphere.course.entity.CourseDifficulty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CourseRequest(
        @NotBlank(message = "Course title is required")
        @Size(min = 3, max = 180, message = "Title must be between 3 and 180 characters")
        String title,

        @Size(max = 200, message = "Slug must not exceed 200 characters")
        String slug,

        @NotBlank(message = "Description is required")
        @Size(min = 20, max = 5000, message = "Description must be between 20 and 5000 characters")
        String description,

        @NotBlank(message = "Category is required")
        String categoryId,

        @NotNull(message = "Difficulty is required")
        CourseDifficulty difficulty,

        @NotBlank(message = "Language is required")
        @Size(max = 64)
        String language,

        @Size(max = 500)
        String thumbnailUrl,

        @Min(value = 0, message = "Estimated duration cannot be negative")
        Integer estimatedDurationMinutes,

        List<@NotBlank @Size(max = 300) String> learningOutcomes,

        List<@NotBlank @Size(max = 300) String> prerequisites
) {
}
