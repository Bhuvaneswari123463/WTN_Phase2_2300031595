package com.learnsphere.enrollment.dto.response;

import java.math.BigDecimal;
import java.util.List;

public final class EnrollmentAnalyticsDtos {

    private EnrollmentAnalyticsDtos() {}

    public record NamedCount(String label, long value) {}
    public record DailyTrendPoint(String date, long enrollments, long completions) {}
    public record ActivityPoint(String date, long lessonsCompleted) {}

    public record CourseProgressItem(
            String enrollmentId,
            String courseId,
            String courseTitle,
            String instructorName,
            String status,
            BigDecimal progressPercentage,
            BigDecimal lessonProgressPercentage,
            int completedLessons,
            int totalLessons,
            int completedAssignments,
            int totalAssignments,
            int completedQuizzes,
            int totalQuizzes,
            String enrolledAt,
            String lastAccessedAt,
            String completedAt
    ) {}

    public record RecentActivityItem(
            String type,
            String courseId,
            String courseTitle,
            String description,
            String occurredAt
    ) {}

    public record StudentEnrollmentAnalyticsResponse(
            long totalEnrolledCourses,
            long activeCourses,
            long completedCourses,
            long cancelledCourses,
            BigDecimal averageCourseProgress,
            int totalCompletedLessons,
            int totalRequiredLessons,
            int totalCompletedAssignments,
            int totalRequiredAssignments,
            int totalCompletedQuizzes,
            int totalRequiredQuizzes,
            List<CourseProgressItem> courseProgress,
            List<ActivityPoint> weeklyActivity,
            List<NamedCount> statusDistribution,
            List<NamedCount> requiredActivitySummary,
            List<RecentActivityItem> recentActivity,
            String startDate,
            String endDate
    ) {}

    public record CourseEnrollmentMetric(
            String courseId,
            String courseTitle,
            long totalEnrollments,
            long activeStudents,
            long completedStudents,
            long cancelledEnrollments,
            BigDecimal averageProgress,
            BigDecimal completionRate,
            BigDecimal averageRating,
            long reviewCount
    ) {}

    public record StudentPerformanceRow(
            String enrollmentId,
            String studentId,
            String studentName,
            String courseId,
            String courseTitle,
            String enrolledAt,
            BigDecimal lessonProgressPercentage,
            int completedLessons,
            int totalLessons,
            int completedAssignments,
            int totalAssignments,
            int completedQuizzes,
            int totalQuizzes,
            BigDecimal overallProgressPercentage,
            String status,
            String lastAccessedAt,
            String completedAt
    ) {}

    public record AttentionStudentItem(
            String enrollmentId,
            String studentId,
            String studentName,
            String courseId,
            String courseTitle,
            BigDecimal progressPercentage,
            String lastAccessedAt,
            String reason
    ) {}

    public record InstructorEnrollmentAnalyticsResponse(
            String selectedCourseId,
            long totalEnrollments,
            long uniqueStudents,
            long activeEnrollments,
            long completedEnrollments,
            long cancelledEnrollments,
            BigDecimal completionRate,
            BigDecimal averageProgress,
            BigDecimal averageRating,
            long totalReviews,
            String completionRateFormula,
            List<DailyTrendPoint> enrollmentTrend,
            List<CourseEnrollmentMetric> byCourse,
            List<NamedCount> progressDistribution,
            List<NamedCount> ratingDistribution,
            List<StudentPerformanceRow> studentPerformance,
            List<AttentionStudentItem> studentsRequiringAttention,
            String startDate,
            String endDate
    ) {}

    public record AdminEnrollmentAnalyticsResponse(
            long totalEnrollments,
            long uniqueStudents,
            long activeEnrollments,
            long completedEnrollments,
            long cancelledEnrollments,
            BigDecimal completionRate,
            BigDecimal averageProgress,
            BigDecimal averageRating,
            long totalReviews,
            String completionRateFormula,
            List<DailyTrendPoint> enrollmentTrend,
            List<NamedCount> statusDistribution,
            List<NamedCount> progressDistribution,
            List<NamedCount> ratingDistribution,
            List<CourseEnrollmentMetric> topCourses,
            String startDate,
            String endDate
    ) {}
}
