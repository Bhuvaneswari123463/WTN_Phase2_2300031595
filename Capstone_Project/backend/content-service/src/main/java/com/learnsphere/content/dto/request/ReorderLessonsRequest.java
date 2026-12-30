package com.learnsphere.content.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record ReorderLessonsRequest(
        @NotEmpty(message = "Ordered lesson IDs are required")
        List<@NotBlank String> lessonIds
) {
}
