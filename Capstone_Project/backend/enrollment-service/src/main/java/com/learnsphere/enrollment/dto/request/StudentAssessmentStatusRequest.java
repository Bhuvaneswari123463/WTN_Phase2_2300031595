package com.learnsphere.enrollment.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public record StudentAssessmentStatusRequest(
        @NotBlank String assessmentId,
        @NotBlank String assessmentType,
        @NotBlank String status,
        boolean passed,
        BigDecimal scorePercentage,
        int attemptCount,
        long sourceVersion,
        String passedAt
) {}
