package com.learnsphere.certificate.dto;

import com.learnsphere.certificate.entity.Certificate.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class CertificateDtos {
    private CertificateDtos() {}

    public record IssueCertificateRequest(
            @NotBlank(message = "Course ID is required") String courseId,
            String studentId
    ) {}

    public record RevokeCertificateRequest(
            @NotBlank(message = "Revocation reason is required") @Size(max = 500) String reason
    ) {}

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last,
            String sort
    ) {}

    public record CertificateEligibilityResponse(
            String courseId,
            boolean eligible,
            boolean alreadyIssued,
            String certificateId,
            String certificateNumber,
            String status,
            int completedLessons,
            int totalRequiredLessons,
            int completedAssignments,
            int totalRequiredAssignments,
            int completedQuizzes,
            int totalRequiredQuizzes,
            BigDecimal progressPercentage,
            String completedAt,
            String reason
    ) {}

    public record CertificateResponse(
            String id,
            String certificateNumber,
            String verificationCode,
            String studentId,
            String studentName,
            String courseId,
            String courseTitle,
            String instructorName,
            String enrollmentId,
            LocalDate completionDate,
            Instant issuedAt,
            Status status,
            String revokedReason,
            Instant revokedAt,
            long pdfSizeBytes,
            boolean notificationSent,
            String verificationUrl,
            String downloadUrl,
            Instant createdAt,
            Instant updatedAt
    ) {}

    /**
     * Public verification response: strictly minimum information.
     * NEVER exposes studentId, email, enrollmentId, or storage details.
     */
    public record PublicVerificationResponse(
            boolean valid,
            String status,
            String certificateNumber,
            String verificationCode,
            String studentName,
            String courseTitle,
            String instructorName,
            LocalDate completionDate,
            Instant issuedAt,
            Instant revokedAt,
            String revokedReason,
            String message
    ) {}

    public record AdminCertificateStatsResponse(
            long totalCertificates,
            long issuedCertificates,
            long revokedCertificates
    ) {}
}
