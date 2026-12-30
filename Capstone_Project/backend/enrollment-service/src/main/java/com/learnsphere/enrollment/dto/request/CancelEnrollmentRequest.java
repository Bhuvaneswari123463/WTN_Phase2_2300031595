package com.learnsphere.enrollment.dto.request;

import jakarta.validation.constraints.Size;

public record CancelEnrollmentRequest(
        @Size(max = 500, message = "Cancellation reason must not exceed 500 characters")
        String reason
) {
}
