package com.learnsphere.enrollment.controller;

import com.learnsphere.enrollment.dto.request.StudentAssessmentStatusRequest;
import com.learnsphere.enrollment.dto.request.SyncCourseAssessmentsRequest;
import com.learnsphere.enrollment.dto.request.SyncCourseLessonsRequest;
import com.learnsphere.enrollment.service.EnrollmentService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/enrollments")
public class InternalEnrollmentController {

    private final EnrollmentService enrollmentService;

    public InternalEnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @GetMapping("/check")
    public ResponseEntity<Map<String, Object>> check(
            @RequestParam String studentId,
            @RequestParam String courseId
    ) {
        return ResponseEntity.ok(enrollmentService.internalCheckEnrollment(studentId, courseId));
    }

    @GetMapping("/access")
    public ResponseEntity<Map<String, Object>> access(
            @RequestParam String studentId,
            @RequestParam String courseId
    ) {
        return ResponseEntity.ok(enrollmentService.internalAccessCheck(studentId, courseId));
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> summary(
            @RequestParam String studentId,
            @RequestParam String courseId
    ) {
        return ResponseEntity.ok(enrollmentService.internalSummary(studentId, courseId));
    }

    @GetMapping("/progress-summary")
    public ResponseEntity<Map<String, Object>> progressSummary(
            @RequestParam String studentId,
            @RequestParam String courseId
    ) {
        return ResponseEntity.ok(enrollmentService.internalProgressSummary(studentId, courseId));
    }

    @GetMapping("/assessment-eligibility")
    public ResponseEntity<Map<String, Object>> assessmentEligibility(
            @RequestParam String studentId,
            @RequestParam String courseId
    ) {
        return ResponseEntity.ok(enrollmentService.internalAssessmentEligibility(studentId, courseId));
    }

    @GetMapping("/certificate-eligibility")
    public ResponseEntity<Map<String, Object>> certificateEligibility(
            @RequestParam String studentId,
            @RequestParam String courseId
    ) {
        return ResponseEntity.ok(enrollmentService.internalCertificateEligibility(studentId, courseId));
    }

    @PutMapping("/courses/{courseId}/lessons/sync")
    public ResponseEntity<Void> syncCourseLessons(
            @PathVariable String courseId,
            @Valid @RequestBody SyncCourseLessonsRequest request
    ) {
        enrollmentService.syncCourseLessons(courseId, request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/courses/{courseId}/assessments/sync")
    public ResponseEntity<Void> syncCourseAssessments(
            @PathVariable String courseId,
            @Valid @RequestBody SyncCourseAssessmentsRequest request
    ) {
        enrollmentService.syncCourseAssessments(courseId, request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/courses/{courseId}/students/{studentId}/assessment-status")
    public ResponseEntity<Void> syncStudentAssessmentStatus(
            @PathVariable String courseId,
            @PathVariable String studentId,
            @Valid @RequestBody StudentAssessmentStatusRequest request
    ) {
        enrollmentService.syncStudentAssessmentStatus(courseId, studentId, request);
        return ResponseEntity.noContent().build();
    }
}
