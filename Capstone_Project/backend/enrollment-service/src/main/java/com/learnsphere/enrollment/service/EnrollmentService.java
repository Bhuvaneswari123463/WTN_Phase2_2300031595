package com.learnsphere.enrollment.service;

import com.learnsphere.enrollment.dto.request.CancelEnrollmentRequest;
import com.learnsphere.enrollment.dto.request.EnrollRequest;
import com.learnsphere.enrollment.dto.request.LessonProgressRequest;
import com.learnsphere.enrollment.dto.request.ReviewReplyRequest;
import com.learnsphere.enrollment.dto.request.ReviewRequest;
import com.learnsphere.enrollment.dto.request.StudentAssessmentStatusRequest;
import com.learnsphere.enrollment.dto.request.SyncCourseAssessmentsRequest;
import com.learnsphere.enrollment.dto.request.SyncCourseLessonsRequest;
import com.learnsphere.enrollment.dto.response.EnrollmentResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.AdminEnrollmentStatsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseEnrollmentStatsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseReviewsPageResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseStudentResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.EnrollmentHistoryResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.EnrollmentStatusResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.InstructorStatsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ProgressSummaryResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ResumeLearningResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ReviewResponse;
import com.learnsphere.enrollment.dto.response.PageResponse;
import com.learnsphere.enrollment.entity.EnrollmentStatus;
import java.util.List;
import java.util.Map;

public interface EnrollmentService {

    record EnrollResult(EnrollmentResponse enrollment, boolean created) {
    }

    // Student Enrollments
    EnrollResult enroll(String studentId, EnrollRequest request);
    PageResponse<EnrollmentResponse> listMyCourses(
            String studentId, EnrollmentStatus status, String q, int page, int size, String sort);
    EnrollmentResponse getEnrollment(String enrollmentId, String actorId, String actorRole);
    EnrollmentStatusResponse getCourseStatus(String studentId, String courseId);
    ResumeLearningResponse resumeLearning(String studentId, String courseId);
    EnrollmentResponse cancelEnrollment(
            String enrollmentId, String actorId, String actorRole, CancelEnrollmentRequest request);
    List<EnrollmentHistoryResponse> getHistory(String enrollmentId, String actorId, String actorRole);

    // Progress Foundation
    ProgressSummaryResponse getProgressSummary(String studentId, String courseId);
    ProgressSummaryResponse updateLessonProgress(
            String studentId, String courseId, String lessonId, LessonProgressRequest request);

    // Reviews & Ratings
    CourseReviewsPageResponse listCourseReviews(String courseId, Integer rating, int page, int size, String sort);
    ReviewResponse createReview(String studentId, String courseId, ReviewRequest request);
    ReviewResponse updateReview(String studentId, String reviewId, ReviewRequest request);
    void deleteReview(String reviewId, String actorId, String actorRole);
    ReviewResponse replyToReview(String instructorId, String actorRole, String reviewId, ReviewReplyRequest request);

    // Instructor
    PageResponse<CourseStudentResponse> listCourseStudents(
            String courseId, String actorId, String actorRole,
            EnrollmentStatus status, String q, int page, int size, String sort);
    CourseEnrollmentStatsResponse getCourseStatistics(String courseId, String actorId, String actorRole);
    InstructorStatsResponse getInstructorStatistics(String instructorId);
    PageResponse<ReviewResponse> listInstructorReviews(
            String instructorId, String courseId, Integer rating, int page, int size);

    // Admin
    PageResponse<EnrollmentResponse> listAdminEnrollments(
            EnrollmentStatus status, String q, int page, int size, String sort);
    AdminEnrollmentStatsResponse getAdminStatistics();

    // Internal
    Map<String, Object> internalCheckEnrollment(String studentId, String courseId);
    Map<String, Object> internalAccessCheck(String studentId, String courseId);
    Map<String, Object> internalSummary(String studentId, String courseId);
    Map<String, Object> internalProgressSummary(String studentId, String courseId);
    Map<String, Object> internalAssessmentEligibility(String studentId, String courseId);
    Map<String, Object> internalCertificateEligibility(String studentId, String courseId);
    void syncCourseLessons(String courseId, SyncCourseLessonsRequest request);
    void syncCourseAssessments(String courseId, SyncCourseAssessmentsRequest request);
    void syncStudentAssessmentStatus(String courseId, String studentId, StudentAssessmentStatusRequest request);
}
