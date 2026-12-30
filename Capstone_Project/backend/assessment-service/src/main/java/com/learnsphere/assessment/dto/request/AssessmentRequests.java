package com.learnsphere.assessment.dto.request;

import com.learnsphere.assessment.entity.AssessmentEnums.QuestionType;
import com.learnsphere.assessment.entity.AssessmentEnums.ReviewPolicy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AssessmentRequests {
    private AssessmentRequests() {}

    public record AssignmentRequest(
            @NotBlank(message = "Course ID is required") String courseId,
            String sectionId,
            @NotBlank(message = "Title is required") @Size(max = 200) String title,
            @Size(max = 1000) String description,
            @NotBlank(message = "Instructions are required") String instructions,
            @NotNull(message = "Max marks are required") @DecimalMin(value = "0.01") BigDecimal maxMarks,
            @NotNull(message = "Passing marks are required") @DecimalMin(value = "0.00") BigDecimal passingMarks,
            Instant dueAt,
            Boolean lateSubmissionAllowed,
            Boolean requiredForCompletion,
            @Size(max = 255) String allowedFormats,
            @Min(1) @Max(20) Integer maxAttempts
    ) {}

    public record GradeSubmissionRequest(
            @NotNull(message = "Marks are required") @DecimalMin(value = "0.00") BigDecimal marks,
            @Size(max = 4000) String feedback
    ) {}

    public record RequestRevisionRequest(
            @NotBlank(message = "Revision feedback is required") @Size(max = 4000) String feedback
    ) {}

    public record QuizRequest(
            @NotBlank(message = "Course ID is required") String courseId,
            String sectionId,
            @NotBlank(message = "Title is required") @Size(max = 200) String title,
            @Size(max = 1000) String description,
            String instructions,
            @Min(1) @Max(300) Integer durationMinutes,
            @DecimalMin("0.00") BigDecimal passingPercentage,
            @Min(1) @Max(20) Integer maxAttempts,
            Boolean requiredForCompletion,
            Boolean randomizeQuestions,
            Boolean randomizeOptions,
            ReviewPolicy reviewPolicy
    ) {}

    public record OptionInput(
            @NotBlank(message = "Option text is required") @Size(max = 1000) String optionText,
            boolean correct
    ) {}

    public record QuestionRequest(
            @NotBlank(message = "Question text is required") String questionText,
            @NotNull(message = "Question type is required") QuestionType questionType,
            @NotNull(message = "Marks are required") @DecimalMin(value = "0.01") BigDecimal marks,
            @Size(max = 2000) String explanation,
            @NotEmpty(message = "Answer options are required") @Valid List<OptionInput> options
    ) {}

    public record ReorderQuestionsRequest(
            @NotEmpty List<@NotBlank String> questionIds
    ) {}

    public record SaveAnswerItem(
            @NotBlank String questionId,
            List<String> selectedOptionIds,
            Boolean flaggedForReview
    ) {}

    public record SaveAnswersRequest(
            @NotEmpty @Valid List<SaveAnswerItem> answers
    ) {}
}
