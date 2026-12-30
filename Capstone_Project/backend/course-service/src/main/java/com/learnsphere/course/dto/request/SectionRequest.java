package com.learnsphere.course.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SectionRequest(
        @NotBlank(message = "Section title is required")
        @Size(min = 2, max = 180, message = "Section title must be between 2 and 180 characters")
        String title,

        @Size(max = 1000)
        String description,

        @Min(value = 0, message = "Estimated duration cannot be negative")
        Integer estimatedDurationMinutes
) {
}
