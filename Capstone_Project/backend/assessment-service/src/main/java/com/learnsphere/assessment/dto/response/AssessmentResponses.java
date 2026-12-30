package com.learnsphere.assessment.dto.response;

import com.learnsphere.assessment.entity.AssessmentEnums.AssessmentStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.AttemptStatus;
import com.learnsphere.assessment.entity.AssessmentEnums.QuestionType;
import com.learnsphere.assessment.entity.AssessmentEnums.ReviewPolicy;
import com.learnsphere.assessment.entity.AssessmentEnums.SubmissionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AssessmentResponses {
    private AssessmentResponses() {}

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last,
            String sort
    ) {}

    public record FileAttachmentResponse(
            String id,
            String fileId,
            String title,
            String originalFilename,
            String contentType,
            long fileSizeBytes,
            Instant createdAt
    ) {}

    public record AssignmentResponse(
            String id,
            String courseId,
            String sectionId,
            String instructorId,
            String title,
            String description,
            String instructions,
            BigDecimal maxMarks,
            BigDecimal passingMarks,
            Instant dueAt,
            boolean lateSubmissionAllowed,
            boolean requiredForCompletion,
            String allowedFormats,
            int maxAttempts,
            AssessmentStatus status,
            int versionNumber,
            Instant publishedAt,
            Instant createdAt,
            Instant updatedAt,
            List<FileAttachmentResponse> attachments,
            long submissionCount,
            long pendingGradingCount,
            long passedCount
    ) {}

    public record GradeRecordResponse(
            String id,
            BigDecimal marks,
            BigDecimal maxMarks,
            BigDecimal percentage,
            boolean passed,
            String feedback,
            String gradedBy,
            String gradedByRole,
            Instant createdAt
    ) {}

    public record SubmissionHistoryResponse(
            String id,
            String fromStatus,
            String toStatus,
            String actorId,
            String actorRole,
            String note,
            Instant createdAt
    ) {}

    public record SubmissionResponse(
            String id,
            String assignmentId,
            String assignmentTitle,
            String courseId,
            String studentId,
            String studentName,
            int attemptNumber,
            String textAnswer,
            SubmissionStatus status,
            boolean late,
            BigDecimal marks,
            BigDecimal maxMarks,
            BigDecimal passingMarks,
            BigDecimal percentage,
            Boolean passed,
            String feedback,
            String gradedBy,
            Instant gradedAt,
            Instant submittedAt,
            Instant updatedAt,
            List<FileAttachmentResponse> attachments,
            List<GradeRecordResponse> gradeHistory,
            List<SubmissionHistoryResponse> statusHistory
    ) {}

    public record MyAssignmentSummaryResponse(
            String assignmentId,
            String courseId,
            String title,
            BigDecimal maxMarks,
            BigDecimal passingMarks,
            Instant dueAt,
            boolean requiredForCompletion,
            int maxAttempts,
            int usedAttempts,
            boolean passed,
            SubmissionStatus latestStatus,
            BigDecimal latestMarks,
            BigDecimal latestPercentage,
            String latestSubmissionId,
            boolean canSubmit
    ) {}

    public record AssignmentStatisticsResponse(
            String assignmentId,
            long totalSubmissions,
            long uniqueStudentsSubmitted,
            long pendingGrading,
            long gradedCount,
            long returnedForRevision,
            long passedCount,
            long failedCount,
            BigDecimal averageScorePercentage
    ) {}

    // ---------------- Quiz Instructor DTOs ----------------

    public record QuestionOptionResponse(
            String id,
            String optionText,
            boolean correct,
            int position
    ) {}

    public record QuestionResponse(
            String id,
            String quizId,
            String questionText,
            QuestionType questionType,
            BigDecimal marks,
            String explanation,
            int position,
            List<QuestionOptionResponse> options
    ) {}

    public record QuizResponse(
            String id,
            String courseId,
            String sectionId,
            String instructorId,
            String title,
            String description,
            String instructions,
            int durationMinutes,
            BigDecimal passingPercentage,
            int maxAttempts,
            boolean requiredForCompletion,
            boolean randomizeQuestions,
            boolean randomizeOptions,
            ReviewPolicy reviewPolicy,
            AssessmentStatus status,
            int currentVersionNumber,
            int questionCount,
            BigDecimal totalMarks,
            Instant publishedAt,
            Instant createdAt,
            Instant updatedAt,
            List<QuestionResponse> questions
    ) {}

    // ---------------- Quiz Student Attempt DTOs (NO isCorrect / NO explanation!) ----------------

    public record AttemptOptionResponse(
            String id,
            String optionText
    ) {}

    public record AttemptQuestionResponse(
            String id,
            String questionText,
            QuestionType questionType,
            BigDecimal marks,
            List<AttemptOptionResponse> options,
            List<String> selectedOptionIds,
            boolean flaggedForReview
    ) {}

    public record QuizAttemptViewResponse(
            String attemptId,
            String quizId,
            String quizTitle,
            String instructions,
            String courseId,
            int attemptNumber,
            int maxAttempts,
            AttemptStatus status,
            int durationMinutes,
            BigDecimal totalMarks,
            BigDecimal passingPercentage,
            Instant startedAt,
            Instant expiresAt,
            Instant serverNow,
            long remainingSeconds,
            List<AttemptQuestionResponse> questions
    ) {}

    public record QuizResultQuestionReview(
            String questionId,
            String questionText,
            QuestionType questionType,
            BigDecimal marks,
            BigDecimal awardedMarks,
            Boolean correct,
            List<String> selectedOptionIds,
            List<String> correctOptionIds,
            String explanation
    ) {}

    public record QuizAttemptResultResponse(
            String attemptId,
            String quizId,
            String quizTitle,
            String courseId,
            int attemptNumber,
            int maxAttempts,
            int remainingAttempts,
            AttemptStatus status,
            boolean autoSubmitted,
            BigDecimal obtainedMarks,
            BigDecimal totalMarks,
            BigDecimal percentage,
            BigDecimal passingPercentage,
            Boolean passed,
            ReviewPolicy reviewPolicy,
            boolean reviewAllowed,
            Instant startedAt,
            Instant submittedAt,
            List<QuizResultQuestionReview> questionReviews
    ) {}

    public record QuizAttemptSummaryResponse(
            String attemptId,
            int attemptNumber,
            AttemptStatus status,
            boolean autoSubmitted,
            BigDecimal obtainedMarks,
            BigDecimal totalMarks,
            BigDecimal percentage,
            Boolean passed,
            Instant startedAt,
            Instant expiresAt,
            Instant submittedAt
    ) {}

    public record QuizAnalyticsResponse(
            String quizId,
            long totalAttempts,
            long completedAttempts,
            long uniqueStudents,
            long passedStudents,
            BigDecimal passRatePercentage,
            BigDecimal averageScorePercentage,
            BigDecimal highestScorePercentage
    ) {}

    public record CourseAssessmentAnalyticsResponse(
            String courseId,
            long publishedAssignments,
            long requiredAssignments,
            long publishedQuizzes,
            long requiredQuizzes,
            long pendingGradingCount,
            long totalSyncPending
    ) {}

    public record InstructorAssessmentStatsResponse(
            long pendingGradingCount,
            long publishedAssignments,
            long publishedQuizzes
    ) {}
}
