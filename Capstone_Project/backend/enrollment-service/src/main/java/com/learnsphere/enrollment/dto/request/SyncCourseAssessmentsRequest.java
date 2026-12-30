package com.learnsphere.enrollment.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record SyncCourseAssessmentsRequest(
        @NotNull @Valid List<AssessmentEntry> assessments,
        int curriculumVersion
) {
    public record AssessmentEntry(
            @NotBlank String assessmentId,
            @NotBlank String assessmentType,
            @NotBlank String title,
            boolean requiredForCompletion,
            boolean published,
            int versionNumber
    ) {}
}
