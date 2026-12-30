package com.learnsphere.enrollment.dto.response;

import com.learnsphere.enrollment.entity.EnrollmentStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record EnrollmentResponse(
        String id,
        String studentId,
        String studentName,
        String courseId,
        String courseTitle,
        String courseSlug,
        String courseThumbnailUrl,
        String instructorId,
        String instructorName,
        EnrollmentStatus status,
        int completedLessonsCount,
        int totalLessonsSnapshot,
        int completedAssignmentsCount,
        int totalAssignmentsSnapshot,
        int completedQuizzesCount,
        int totalQuizzesSnapshot,
        BigDecimal lessonProgressPercentage,
        BigDecimal progressPercentage,
        boolean assessmentsSynced,
        String lastAccessedLessonId,
        Instant lastAccessedAt,
        Instant enrolledAt,
        Instant cancelledAt,
        Instant completedAt,
        Instant updatedAt,
        boolean canCancel
) {
}
