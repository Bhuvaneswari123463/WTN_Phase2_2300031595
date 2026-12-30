package com.learnsphere.assessment.dto;

import java.math.BigDecimal;
import java.util.List;

public final class AssessmentAnalyticsDtos {

    private AssessmentAnalyticsDtos() {}

    public record NamedCount(String label, long value) {}

    public record AssignmentPerformancePoint(
            String assignmentId,
            String title,
            String courseId,
            BigDecimal percentage,
            Boolean passed,
            String status,
            String submittedAt
    ) {}

    public record QuizPerformancePoint(
            String quizId,
            String title,
            String courseId,
            int attemptNumber,
            BigDecimal percentage,
            Boolean passed,
            String submittedAt
    ) {}

    public record QuizComparisonItem(
            String quizId,
            String title,
            String courseId,
            long attemptsCount,
            BigDecimal averagePercentage,
            BigDecimal passRate
    ) {}

    public record RecentAssessmentActivity(
            String type,
            String courseId,
            String title,
            String detail,
            String occurredAt
    ) {}

    public record StudentAssessmentAnalyticsResponse(
            long totalAssignmentsSubmitted,
            long pendingAssignments,
            long gradedAssignments,
            long passedAssignments,
            BigDecimal averageAssignmentScore,
            long totalQuizAttempts,
            long passedQuizzes,
            BigDecimal averageQuizScore,
            List<AssignmentPerformancePoint> assignmentPerformance,
            List<QuizPerformancePoint> quizPerformance,
            List<NamedCount> submissionStatusDistribution,
            List<RecentAssessmentActivity> recentActivity,
            String startDate,
            String endDate
    ) {}

    public record InstructorAssessmentAnalyticsResponse(
            String selectedCourseId,
            long totalAssignments,
            long totalQuizzes,
            long totalSubmissions,
            long pendingGrading,
            long gradedSubmissions,
            long passedSubmissions,
            BigDecimal assignmentPassRate,
            long totalQuizAttempts,
            BigDecimal quizPassRate,
            BigDecimal averageQuizScore,
            List<NamedCount> submissionStatusDistribution,
            List<QuizComparisonItem> quizComparison,
            String startDate,
            String endDate
    ) {}

    public record AdminAssessmentAnalyticsResponse(
            long totalAssignments,
            long publishedAssignments,
            long totalQuizzes,
            long publishedQuizzes,
            long totalSubmissions,
            long pendingGrading,
            long gradedSubmissions,
            BigDecimal assignmentPassRate,
            long totalQuizAttempts,
            BigDecimal quizPassRate,
            BigDecimal averageQuizScore,
            List<NamedCount> submissionStatusDistribution,
            List<QuizComparisonItem> topQuizzes,
            String startDate,
            String endDate
    ) {}
}
