package com.learnsphere.course.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record CourseAnalyticsResponse(
        long totalCourses,
        long publishedCourses,
        long draftCourses,
        long archivedCourses,
        BigDecimal averageRating,
        long totalRatings,
        List<NamedCount> statusDistribution,
        List<NamedCount> categoryDistribution,
        List<NamedCount> difficultyDistribution,
        List<CourseRatingItem> topRatedCourses,
        List<CourseSummaryItem> courses,
        String startDate,
        String endDate
) {
    public record NamedCount(String label, long value) {}
    public record CourseRatingItem(
            String courseId,
            String title,
            String slug,
            String instructorName,
            String categoryName,
            String status,
            BigDecimal averageRating,
            int ratingCount,
            int publishedLessonCount
    ) {}
    public record CourseSummaryItem(
            String courseId,
            String title,
            String slug,
            String categoryName,
            String difficulty,
            String status,
            BigDecimal averageRating,
            int ratingCount,
            int publishedLessonCount,
            String createdAt
    ) {}
}
