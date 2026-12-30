package com.learnsphere.enrollment.controller;

import com.learnsphere.enrollment.dto.request.CancelEnrollmentRequest;
import com.learnsphere.enrollment.dto.request.EnrollRequest;
import com.learnsphere.enrollment.dto.request.LessonProgressRequest;
import com.learnsphere.enrollment.dto.response.EnrollmentResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.AdminEnrollmentStatsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseEnrollmentStatsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.CourseStudentResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.EnrollmentHistoryResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.EnrollmentStatusResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.InstructorStatsResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ProgressSummaryResponse;
import com.learnsphere.enrollment.dto.response.EnrollmentSupportResponses.ResumeLearningResponse;
import com.learnsphere.enrollment.dto.response.PageResponse;
import com.learnsphere.enrollment.entity.EnrollmentStatus;
import com.learnsphere.enrollment.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/enrollments")
@Tag(name = "Enrollments & Progress", description = "Course enrollments, progress foundation, rosters, and analytics")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Idempotently enroll the authenticated student in a published course")
    public ResponseEntity<EnrollmentResponse> enroll(
            @Valid @RequestBody EnrollRequest request,
            Authentication auth
    ) {
        EnrollmentService.EnrollResult result = enrollmentService.enroll(auth.getName(), request);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.enrollment());
    }

    @GetMapping("/my-courses")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "List the authenticated student's enrolled courses")
    public ResponseEntity<PageResponse<EnrollmentResponse>> myCourses(
            @RequestParam(required = false) EnrollmentStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "enrolledAt,desc") String sort,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.listMyCourses(auth.getName(), status, q, page, size, sort));
    }

    @GetMapping("/course/{courseId}/status")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Check enrollment eligibility and current status for a course")
    public ResponseEntity<EnrollmentStatusResponse> courseStatus(
            @PathVariable String courseId,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.getCourseStatus(auth.getName(), courseId));
    }

    @GetMapping("/course/{courseId}/resume")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get resume-learning state for an enrolled course")
    public ResponseEntity<ResumeLearningResponse> resume(
            @PathVariable String courseId,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.resumeLearning(auth.getName(), courseId));
    }

    @GetMapping("/course/{courseId}/progress")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get progress summary and verified completed lessons")
    public ResponseEntity<ProgressSummaryResponse> progress(
            @PathVariable String courseId,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.getProgressSummary(auth.getName(), courseId));
    }

    @PutMapping("/course/{courseId}/lessons/{lessonId}/progress")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Mark a validated lesson complete/incomplete (pending Phase 5 content catalog)")
    public ResponseEntity<ProgressSummaryResponse> updateLessonProgress(
            @PathVariable String courseId,
            @PathVariable String lessonId,
            @Valid @RequestBody LessonProgressRequest request,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.updateLessonProgress(auth.getName(), courseId, lessonId, request));
    }

    @GetMapping("/course/{courseId}/students")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    @Operation(summary = "List enrolled students for an owned course")
    public ResponseEntity<PageResponse<CourseStudentResponse>> courseStudents(
            @PathVariable String courseId,
            @RequestParam(required = false) EnrollmentStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "enrolledAt,desc") String sort,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.listCourseStudents(
                courseId, auth.getName(), extractRole(auth), status, q, page, size, sort));
    }

    @GetMapping("/course/{courseId}/statistics")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    @Operation(summary = "Get enrollment and rating statistics for an owned course")
    public ResponseEntity<CourseEnrollmentStatsResponse> courseStatistics(
            @PathVariable String courseId,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.getCourseStatistics(courseId, auth.getName(), extractRole(auth)));
    }

    @GetMapping("/instructor/courses/statistics")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Get aggregated enrollment counts across instructor-owned courses")
    public ResponseEntity<InstructorStatsResponse> instructorStatistics(Authentication auth) {
        return ResponseEntity.ok(enrollmentService.getInstructorStatistics(auth.getName()));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all enrollments with search, status filter, and pagination")
    public ResponseEntity<PageResponse<EnrollmentResponse>> adminList(
            @RequestParam(required = false) EnrollmentStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "enrolledAt,desc") String sort
    ) {
        return ResponseEntity.ok(enrollmentService.listAdminEnrollments(status, q, page, size, sort));
    }

    @GetMapping("/admin/statistics")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get platform-wide enrollment and review statistics")
    public ResponseEntity<AdminEnrollmentStatsResponse> adminStatistics() {
        return ResponseEntity.ok(enrollmentService.getAdminStatistics());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get enrollment details (student owner, course instructor, or admin)")
    public ResponseEntity<EnrollmentResponse> getById(@PathVariable String id, Authentication auth) {
        return ResponseEntity.ok(enrollmentService.getEnrollment(id, auth.getName(), extractRole(auth)));
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Get enrollment status audit history")
    public ResponseEntity<List<EnrollmentHistoryResponse>> getHistory(@PathVariable String id, Authentication auth) {
        return ResponseEntity.ok(enrollmentService.getHistory(id, auth.getName(), extractRole(auth)));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    @Operation(summary = "Cancel an eligible active enrollment")
    public ResponseEntity<EnrollmentResponse> cancel(
            @PathVariable String id,
            @Valid @RequestBody(required = false) CancelEnrollmentRequest request,
            Authentication auth
    ) {
        return ResponseEntity.ok(enrollmentService.cancelEnrollment(id, auth.getName(), extractRole(auth), request));
    }

    private String extractRole(Authentication auth) {
        if (auth == null) {
            return "";
        }
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst()
                .orElse("");
    }
}
