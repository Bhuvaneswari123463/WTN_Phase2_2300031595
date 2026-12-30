package com.learnsphere.course.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record ReorderSectionsRequest(
        @NotEmpty(message = "Ordered section IDs are required")
        List<@NotBlank String> sectionIds
) {
}
