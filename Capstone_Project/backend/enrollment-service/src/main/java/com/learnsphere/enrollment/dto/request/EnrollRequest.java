package com.learnsphere.enrollment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EnrollRequest(
        @NotBlank(message = "Course ID is required")
        @Size(max = 36, message = "Invalid course ID")
        String courseId
) {
}
