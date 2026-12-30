package com.learnsphere.assessment.client;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "enrollment-service", configuration = FeignInternalKeyConfig.class)
public interface EnrollmentServiceClient {

    @GetMapping("/internal/enrollments/check")
    EnrollmentCheckDto checkEnrollment(
            @RequestParam("studentId") String studentId,
            @RequestParam("courseId") String courseId);

    @PutMapping("/internal/enrollments/courses/{courseId}/assessments/sync")
    void syncCourseAssessments(
            @PathVariable("courseId") String courseId,
            @RequestBody SyncAssessmentsPayload payload);

    @PutMapping("/internal/enrollments/courses/{courseId}/students/{studentId}/assessment-status")
    void syncStudentAssessmentStatus(
            @PathVariable("courseId") String courseId,
            @PathVariable("studentId") String studentId,
            @RequestBody StudentAssessmentStatusPayload payload);

    record EnrollmentCheckDto(boolean enrolled, String enrollmentId, String status) {}

    record SyncAssessmentsPayload(List<AssessmentEntry> assessments, int curriculumVersion) {}

    record AssessmentEntry(
            String assessmentId,
            String assessmentType,
            String title,
            boolean requiredForCompletion,
            boolean published,
            int versionNumber) {}

    record StudentAssessmentStatusPayload(
            String assessmentId,
            String assessmentType,
            String status,
            boolean passed,
            BigDecimal scorePercentage,
            int attemptCount,
            long sourceVersion,
            String passedAt) {}
}
