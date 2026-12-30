package com.learnsphere.enrollment.mapper;

import com.learnsphere.enrollment.dto.response.EnrollmentResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseStudentResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.EnrollmentHistoryResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.LessonProgressItem;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ReviewReplyResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ReviewResponse;
import com.learnsphere.enrollment.entity.CourseReview;
import com.learnsphere.enrollment.entity.Enrollment;
import com.learnsphere.enrollment.entity.EnrollmentStatus;
import com.learnsphere.enrollment.entity.EnrollmentStatusHistory;
import com.learnsphere.enrollment.entity.LessonProgress;
import com.learnsphere.enrollment.entity.ReviewReply;
import java.math.BigDecimal;

public final class EnrollmentMapper {

    private EnrollmentMapper() {
    }

    public static boolean canCancel(Enrollment e) {
        return e.getStatus() == EnrollmentStatus.ACTIVE
                && (e.getProgressPercentage() == null || e.getProgressPercentage().compareTo(BigDecimal.ZERO) == 0);
    }

    public static EnrollmentResponse toResponse(Enrollment e) {
        return new EnrollmentResponse(
                e.getId(),
                e.getStudentId(),
                e.getStudentName(),
                e.getCourseId(),
                e.getCourseTitleSnapshot(),
                e.getCourseSlugSnapshot(),
                e.getCourseThumbnailSnapshot(),
                e.getInstructorId(),
                e.getInstructorNameSnapshot(),
                e.getStatus(),
                e.getCompletedLessonsCount(),
                e.getTotalLessonsSnapshot(),
                e.getCompletedAssignmentsCount(),
                e.getTotalAssignmentsSnapshot(),
                e.getCompletedQuizzesCount(),
                e.getTotalQuizzesSnapshot(),
                e.getLessonProgressPercentage() != null ? e.getLessonProgressPercentage() : BigDecimal.ZERO,
                e.getProgressPercentage(),
                e.isAssessmentsSynced(),
                e.getLastAccessedLessonId(),
                e.getLastAccessedAt(),
                e.getEnrolledAt(),
                e.getCancelledAt(),
                e.getCompletedAt(),
                e.getUpdatedAt(),
                canCancel(e)
        );
    }

    public static CourseStudentResponse toCourseStudent(Enrollment e) {
        return new CourseStudentResponse(
                e.getId(),
                e.getStudentId(),
                e.getStudentName(),
                e.getStatus(),
                e.getProgressPercentage(),
                e.getCompletedLessonsCount(),
                e.getTotalLessonsSnapshot(),
                e.getEnrolledAt(),
                e.getLastAccessedAt()
        );
    }

    public static EnrollmentHistoryResponse toHistory(EnrollmentStatusHistory h) {
        return new EnrollmentHistoryResponse(
                h.getId(),
                h.getFromStatus(),
                h.getToStatus(),
                h.getActorId(),
                h.getActorRole(),
                h.getNote(),
                h.getCreatedAt()
        );
    }

    public static LessonProgressItem toLessonProgress(LessonProgress lp) {
        return new LessonProgressItem(
                lp.getLessonId(),
                lp.isCompleted(),
                lp.getCompletedAt(),
                lp.getLastAccessedAt()
        );
    }

    public static ReviewResponse toReview(CourseReview r, ReviewReply reply) {
        ReviewReplyResponse replyDto = reply == null ? null : new ReviewReplyResponse(
                reply.getId(),
                reply.getInstructorId(),
                reply.getInstructorName(),
                reply.getReplyText(),
                reply.getCreatedAt(),
                reply.getUpdatedAt()
        );
        return new ReviewResponse(
                r.getId(),
                r.getCourseId(),
                r.getStudentId(),
                r.getStudentName(),
                r.getRating(),
                r.getComment(),
                replyDto,
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }
}
