package com.learnsphere.enrollment.dto.response;

import com.learnsphere.enrollment.entity.EnrollmentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record EnrollmentSupportResponses() {

    public record EnrollmentStatusResponse(
            boolean enrolled,
            boolean eligible,
            EnrollmentStatus status,
            String enrollmentId,
            BigDecimal progressPercentage,
            String reason
    ) {
    }

    public record EnrollmentHistoryResponse(
            String id,
            EnrollmentStatus fromStatus,
            EnrollmentStatus toStatus,
            String actorId,
            String actorRole,
            String note,
            Instant createdAt
    ) {
    }

    public record LessonProgressItem(
            String lessonId,
            boolean completed,
            Instant completedAt,
            Instant lastAccessedAt
    ) {
    }

    public record AssessmentProgressItem(
            String assessmentId,
            String assessmentType,
            String title,
            boolean requiredForCompletion,
            String status,
            boolean passed,
            BigDecimal scorePercentage,
            BigDecimal bestScorePercentage,
            int attemptCount,
            Instant passedAt
    ) {
    }

    public record ProgressSummaryResponse(
            String enrollmentId,
            String courseId,
            EnrollmentStatus status,
            int completedLessonsCount,
            int totalLessonsSnapshot,
            BigDecimal lessonProgressPercentage,
            int completedAssignmentsCount,
            int totalAssignmentsSnapshot,
            int completedQuizzesCount,
            int totalQuizzesSnapshot,
            int completedRequiredActivities,
            int totalRequiredActivities,
            BigDecimal progressPercentage,
            boolean assessmentsSynced,
            String lastAccessedLessonId,
            Instant lastAccessedAt,
            Instant completedAt,
            boolean contentLessonsAvailable,
            String pendingIntegrationNote,
            List<LessonProgressItem> lessons,
            List<AssessmentProgressItem> assessments
    ) {
    }

    public record ResumeLearningResponse(
            String enrollmentId,
            String courseId,
            String courseTitle,
            String lastAccessedLessonId,
            BigDecimal progressPercentage,
            boolean contentReady,
            String message
    ) {
    }

    public record CourseStudentResponse(
            String enrollmentId,
            String studentId,
            String studentName,
            EnrollmentStatus status,
            BigDecimal progressPercentage,
            int completedLessonsCount,
            int totalLessonsSnapshot,
            Instant enrolledAt,
            Instant lastAccessedAt
    ) {
    }

    public record CourseEnrollmentStatsResponse(
            String courseId,
            long totalEnrollments,
            long activeEnrollments,
            long completedEnrollments,
            long cancelledEnrollments,
            BigDecimal averageProgressPercentage,
            BigDecimal averageRating,
            long ratingCount
    ) {
    }

    public record InstructorStatsResponse(
            long totalEnrollments,
            long activeEnrollments,
            long completedEnrollments,
            long cancelledEnrollments
    ) {
    }

    public record AdminEnrollmentStatsResponse(
            long totalEnrollments,
            long activeEnrollments,
            long completedEnrollments,
            long cancelledEnrollments,
            long totalActiveReviews,
            long pendingRatingSyncs
    ) {
    }

    public record ReviewReplyResponse(
            String id,
            String instructorId,
            String instructorName,
            String replyText,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ReviewResponse(
            String id,
            String courseId,
            String studentId,
            String studentName,
            int rating,
            String comment,
            ReviewReplyResponse reply,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record CourseReviewsPageResponse(
            String courseId,
            BigDecimal averageRating,
            long ratingCount,
            Map<Integer, Long> distribution,
            PageResponse<ReviewResponse> reviews
    ) {
    }
}
