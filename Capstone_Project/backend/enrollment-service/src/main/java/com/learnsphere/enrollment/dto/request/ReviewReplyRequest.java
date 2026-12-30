package com.learnsphere.enrollment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewReplyRequest(
        @NotBlank(message = "Reply text is required")
        @Size(max = 1500, message = "Reply must not exceed 1500 characters")
        String replyText
) {
}
