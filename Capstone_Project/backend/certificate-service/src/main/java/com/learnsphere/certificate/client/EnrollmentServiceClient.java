package com.learnsphere.certificate.client;

import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "enrollment-service", configuration = FeignInternalKeyConfig.class)
public interface EnrollmentServiceClient {

    @GetMapping("/internal/enrollments/certificate-eligibility")
    EligibilityDto checkCertificateEligibility(
            @RequestParam("studentId") String studentId,
            @RequestParam("courseId") String courseId);

    record EligibilityDto(
            String enrollmentId,
            String status,
            boolean lessonRequirementMet,
            int completedLessons,
            int totalRequiredLessons,
            int completedAssignments,
            int totalRequiredAssignments,
            int completedQuizzes,
            int totalRequiredQuizzes,
            boolean assessmentRequirementVerified,
            BigDecimal progressPercentage,
            String completedAt,
            boolean eligibleForCertificate,
            String reason) {}
}
