package com.learnsphere.certificate.service.impl;

import com.learnsphere.certificate.client.CourseServiceClient;
import com.learnsphere.certificate.client.EnrollmentServiceClient;
import com.learnsphere.certificate.client.UserServiceClient;
import com.learnsphere.certificate.dto.CertificateDtos.AdminCertificateStatsResponse;
import com.learnsphere.certificate.dto.CertificateDtos.CertificateEligibilityResponse;
import com.learnsphere.certificate.dto.CertificateDtos.CertificateResponse;
import com.learnsphere.certificate.dto.CertificateDtos.PageResponse;
import com.learnsphere.certificate.dto.CertificateDtos.PublicVerificationResponse;
import com.learnsphere.certificate.dto.CertificateDtos.RevokeCertificateRequest;
import com.learnsphere.certificate.entity.Certificate;
import com.learnsphere.certificate.entity.Certificate.Status;
import com.learnsphere.certificate.entity.CertificateAuditLog;
import com.learnsphere.certificate.exception.CertificateException;
import com.learnsphere.certificate.repository.CertificateAuditLogRepository;
import com.learnsphere.certificate.repository.CertificateRepository;
import com.learnsphere.certificate.service.CertificateNotificationService;
import com.learnsphere.certificate.service.CertificateService;
import com.learnsphere.certificate.service.CertificateStorageService;
import com.learnsphere.certificate.util.CertificatePdfGenerator;
import com.learnsphere.certificate.util.CertificatePdfGenerator.CertificateRenderData;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CertificateServiceImpl implements CertificateService {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RNG = new SecureRandom();

    private final CertificateRepository certificateRepository;
    private final CertificateAuditLogRepository auditRepository;
    private final EnrollmentServiceClient enrollmentClient;
    private final CourseServiceClient courseClient;
    private final UserServiceClient userClient;
    private final CertificatePdfGenerator pdfGenerator;
    private final CertificateStorageService storageService;
    private final CertificateNotificationService notificationService;
    private final String frontendBaseUrl;

    public CertificateServiceImpl(
            CertificateRepository certificateRepository,
            CertificateAuditLogRepository auditRepository,
            EnrollmentServiceClient enrollmentClient,
            CourseServiceClient courseClient,
            UserServiceClient userClient,
            CertificatePdfGenerator pdfGenerator,
            CertificateStorageService storageService,
            CertificateNotificationService notificationService,
            @Value("${learnsphere.certificates.frontend-base-url:http://localhost:5173}") String frontendBaseUrl) {
        this.certificateRepository = certificateRepository;
        this.auditRepository = auditRepository;
        this.enrollmentClient = enrollmentClient;
        this.courseClient = courseClient;
        this.userClient = userClient;
        this.pdfGenerator = pdfGenerator;
        this.storageService = storageService;
        this.notificationService = notificationService;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    @Override
    @Transactional
    public CertificateEligibilityResponse checkEligibility(String studentId, String courseId, boolean autoIssue) {
        Optional<Certificate> existing = certificateRepository.findByStudentIdAndCourseId(studentId, courseId);
        EnrollmentServiceClient.EligibilityDto elig = fetchEligibility(studentId, courseId);

        if (existing.isPresent()) {
            Certificate c = existing.get();
            return new CertificateEligibilityResponse(
                    courseId, true, true, c.getId(), c.getCertificateNumber(), c.getStatus().name(),
                    elig.completedLessons(), elig.totalRequiredLessons(),
                    elig.completedAssignments(), elig.totalRequiredAssignments(),
                    elig.completedQuizzes(), elig.totalRequiredQuizzes(),
                    elig.progressPercentage(), elig.completedAt(),
                    c.getStatus() == Status.REVOKED ? "Certificate was revoked" : "Certificate already issued");
        }

        if (autoIssue && elig.eligibleForCertificate()) {
            IssueResult issued = issueCertificate(studentId, "STUDENT", studentId, courseId);
            return new CertificateEligibilityResponse(
                    courseId, true, true, issued.certificate().id(), issued.certificate().certificateNumber(),
                    issued.certificate().status().name(),
                    elig.completedLessons(), elig.totalRequiredLessons(),
                    elig.completedAssignments(), elig.totalRequiredAssignments(),
                    elig.completedQuizzes(), elig.totalRequiredQuizzes(),
                    elig.progressPercentage(), elig.completedAt(), "Certificate issued automatically");
        }

        return new CertificateEligibilityResponse(
                courseId, elig.eligibleForCertificate(), false, null, null, elig.status(),
                elig.completedLessons(), elig.totalRequiredLessons(),
                elig.completedAssignments(), elig.totalRequiredAssignments(),
                elig.completedQuizzes(), elig.totalRequiredQuizzes(),
                elig.progressPercentage(), elig.completedAt(), elig.reason());
    }

    @Override
    @Transactional
    public IssueResult issueCertificate(String actorId, String actorRole, String studentId, String courseId) {
        // Strict idempotency check
        Optional<Certificate> existing = certificateRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (existing.isPresent()) {
            return new IssueResult(toResponse(existing.get()), false);
        }

        EnrollmentServiceClient.EligibilityDto elig = fetchEligibility(studentId, courseId);
        if (!elig.eligibleForCertificate()) {
            throw new CertificateException(HttpStatus.CONFLICT, "NOT_ELIGIBLE_FOR_CERTIFICATE",
                    elig.reason() != null ? elig.reason() : "Course completion criteria have not been satisfied");
        }

        CourseServiceClient.CourseSummaryDto course = fetchCourse(courseId);
        UserServiceClient.InternalUserDto student = fetchUser(studentId);

        String certId = UUID.randomUUID().toString();
        String certNumber = "LS-" + Year.now(ZoneOffset.UTC).getValue() + "-" + randomCode(8);
        String verCode = randomCode(14);
        String verifyUrl = frontendBaseUrl + "/verify/" + verCode;
        LocalDate completionDate = parseDate(elig.completedAt());
        Instant now = Instant.now();

        byte[] pdfBytes = pdfGenerator.generatePdf(new CertificateRenderData(
                certNumber, verCode, student.fullName(), course.title(),
                course.instructorName(), completionDate, verifyUrl));
        String objectKey = "certificates/" + courseId + "/" + studentId + "/" + certNumber + ".pdf";
        storageService.storePdf(objectKey, pdfBytes);

        try {
            Certificate cert = new Certificate();
            cert.setId(certId);
            cert.setCertificateNumber(certNumber);
            cert.setVerificationCode(verCode);
            cert.setStudentId(studentId);
            cert.setStudentName(student.fullName());
            cert.setStudentEmail(student.email());
            cert.setCourseId(courseId);
            cert.setCourseTitle(course.title());
            cert.setInstructorId(course.instructorId());
            cert.setInstructorName(course.instructorName());
            cert.setEnrollmentId(elig.enrollmentId());
            cert.setCompletionDate(completionDate);
            cert.setIssuedAt(now);
            cert.setStatus(Status.ISSUED);
            cert.setStorageBucket(storageService.getBucket());
            cert.setStorageKey(objectKey);
            cert.setPdfChecksumSha256(sha256(pdfBytes));
            cert.setPdfSizeBytes(pdfBytes.length);
            cert.setCreatedAt(now);
            cert.setUpdatedAt(now);
            cert = certificateRepository.saveAndFlush(cert);

            recordAudit(cert, "ISSUED", actorId, actorRole, "Issued certificate " + certNumber);

            boolean sent = notificationService.sendIssuedEmail(cert);
            if (sent) {
                cert.setNotificationSent(true);
                cert.setNotificationSentAt(Instant.now());
                cert.setUpdatedAt(Instant.now());
                cert = certificateRepository.saveAndFlush(cert);
                recordAudit(cert, "EMAIL_SENT", "SYSTEM", "SYSTEM", "Notification sent via SMTP");
            } else {
                recordAudit(cert, "EMAIL_FAILED", "SYSTEM", "SYSTEM", "Email delivery deferred/failed; certificate remains valid");
            }
            return new IssueResult(toResponse(cert), true);
        } catch (DataIntegrityViolationException race) {
            storageService.deleteQuietly(objectKey);
            Certificate winner = certificateRepository.findByStudentIdAndCourseId(studentId, courseId)
                    .orElseThrow(() -> race);
            return new IssueResult(toResponse(winner), false);
        } catch (RuntimeException ex) {
            storageService.deleteQuietly(objectKey);
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CertificateResponse> listMyCertificates(String studentId, int page, int size) {
        Page<Certificate> p = certificateRepository.findByStudentIdOrderByIssuedAtDesc(
                studentId, PageRequest.of(Math.max(0, page), clamp(size)));
        return toPage(p.map(this::toResponse), "issuedAt,desc");
    }

    @Override
    @Transactional(readOnly = true)
    public CertificateResponse getCertificate(String certificateId, String actorId, String actorRole) {
        return toResponse(requireAuthorized(certificateId, actorId, actorRole));
    }

    @Override
    @Transactional(readOnly = true)
    public Certificate authorizePdfDownload(String certificateId, String actorId, String actorRole) {
        return requireAuthorized(certificateId, actorId, actorRole);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CertificateResponse> listCourseCertificates(
            String courseId, String actorId, String actorRole, int page, int size) {
        if (!"ADMIN".equals(actorRole)) {
            if (!"INSTRUCTOR".equals(actorRole) || !isCourseOwner(courseId, actorId)) {
                throw new CertificateException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                        "Only the owning instructor or administrator can view course certificates");
            }
        }
        Page<Certificate> p = certificateRepository.findByCourseIdOrderByIssuedAtDesc(
                courseId, PageRequest.of(Math.max(0, page), clamp(size)));
        return toPage(p.map(this::toResponse), "issuedAt,desc");
    }

    @Override
    @Transactional(readOnly = true)
    public PublicVerificationResponse verifyPublic(String identifier) {
        if (!StringUtils.hasText(identifier)) {
            return invalidResponse("Verification identifier is required");
        }
        String key = identifier.trim();
        Optional<Certificate> found = certificateRepository.findByVerificationCodeIgnoreCase(key)
                .or(() -> certificateRepository.findByCertificateNumberIgnoreCase(key));
        if (found.isEmpty()) {
            return invalidResponse("No certificate matches this verification code or certificate number.");
        }
        Certificate c = found.get();
        boolean valid = c.getStatus() == Status.ISSUED;
        return new PublicVerificationResponse(
                valid,
                c.getStatus().name(),
                c.getCertificateNumber(),
                c.getVerificationCode(),
                c.getStudentName(),
                c.getCourseTitle(),
                c.getInstructorName(),
                c.getCompletionDate(),
                c.getIssuedAt(),
                c.getRevokedAt(),
                valid ? null : c.getRevokedReason(),
                valid ? "This certificate is authentic and valid."
                        : "This certificate has been revoked and is no longer valid.");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CertificateResponse> listAdminCertificates(Status status, String q, int page, int size) {
        Page<Certificate> p = certificateRepository.searchAdmin(
                status, StringUtils.hasText(q) ? q.trim() : null,
                PageRequest.of(Math.max(0, page), clamp(size)));
        return toPage(p.map(this::toResponse), "issuedAt,desc");
    }

    @Override
    @Transactional(readOnly = true)
    public AdminCertificateStatsResponse getAdminStats() {
        return new AdminCertificateStatsResponse(
                certificateRepository.count(),
                certificateRepository.countByStatus(Status.ISSUED),
                certificateRepository.countByStatus(Status.REVOKED));
    }

    @Override
    @Transactional
    public CertificateResponse revokeCertificate(
            String certificateId, String actorId, String actorRole, RevokeCertificateRequest request) {
        Certificate c = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new CertificateException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Certificate not found"));
        if (c.getStatus() == Status.REVOKED) {
            return toResponse(c);
        }
        Instant now = Instant.now();
        String reason = request.reason().trim().replaceAll("<[^>]+>", "");
        c.setStatus(Status.REVOKED);
        c.setRevokedReason(reason);
        c.setRevokedBy(actorId);
        c.setRevokedAt(now);
        c.setUpdatedAt(now);
        c = certificateRepository.saveAndFlush(c);
        recordAudit(c, "REVOKED", actorId, actorRole, reason);
        return toResponse(c);
    }

    // ---------------- Helpers ----------------

    private Certificate requireAuthorized(String certificateId, String actorId, String actorRole) {
        Certificate c = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new CertificateException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Certificate not found"));
        if ("ADMIN".equals(actorRole) || c.getStudentId().equals(actorId)) {
            return c;
        }
        if ("INSTRUCTOR".equals(actorRole) && isCourseOwner(c.getCourseId(), actorId)) {
            return c;
        }
        throw new CertificateException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have permission to access this certificate");
    }

    private EnrollmentServiceClient.EligibilityDto fetchEligibility(String studentId, String courseId) {
        try {
            EnrollmentServiceClient.EligibilityDto dto = enrollmentClient.checkCertificateEligibility(studentId, courseId);
            if (dto == null) {
                throw new CertificateException(HttpStatus.SERVICE_UNAVAILABLE, "ENROLLMENT_UNAVAILABLE",
                        "Unable to verify eligibility");
            }
            return dto;
        } catch (CertificateException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new CertificateException(HttpStatus.SERVICE_UNAVAILABLE, "ENROLLMENT_UNAVAILABLE",
                    "EnrollmentService is temporarily unavailable");
        }
    }

    private CourseServiceClient.CourseSummaryDto fetchCourse(String courseId) {
        try {
            CourseServiceClient.CourseSummaryDto c = courseClient.getCourseSummary(courseId);
            if (c == null || !c.exists()) {
                throw new CertificateException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found");
            }
            return c;
        } catch (CertificateException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new CertificateException(HttpStatus.SERVICE_UNAVAILABLE, "COURSE_UNAVAILABLE",
                    "CourseService is temporarily unavailable");
        }
    }

    private UserServiceClient.InternalUserDto fetchUser(String userId) {
        try {
            UserServiceClient.InternalUserDto u = userClient.getUser(userId);
            if (u == null || !StringUtils.hasText(u.fullName())) {
                throw new CertificateException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Student profile not found");
            }
            return u;
        } catch (CertificateException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new CertificateException(HttpStatus.SERVICE_UNAVAILABLE, "USER_UNAVAILABLE",
                    "UserService is temporarily unavailable");
        }
    }

    private boolean isCourseOwner(String courseId, String instructorId) {
        try {
            CourseServiceClient.CourseOwnershipDto o = courseClient.checkOwnership(courseId, instructorId);
            return o != null && o.owner();
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private void recordAudit(Certificate cert, String action, String actorId, String role, String note) {
        CertificateAuditLog log = new CertificateAuditLog();
        log.setId(UUID.randomUUID().toString());
        log.setCertificate(cert);
        log.setAction(action);
        log.setActorId(actorId);
        log.setActorRole(role);
        log.setNote(note != null && note.length() > 480 ? note.substring(0, 480) : note);
        log.setCreatedAt(Instant.now());
        auditRepository.save(log);
    }

    private CertificateResponse toResponse(Certificate c) {
        return new CertificateResponse(
                c.getId(), c.getCertificateNumber(), c.getVerificationCode(),
                c.getStudentId(), c.getStudentName(), c.getCourseId(), c.getCourseTitle(),
                c.getInstructorName(), c.getEnrollmentId(), c.getCompletionDate(), c.getIssuedAt(),
                c.getStatus(), c.getRevokedReason(), c.getRevokedAt(), c.getPdfSizeBytes(),
                c.isNotificationSent(),
                frontendBaseUrl + "/verify/" + c.getVerificationCode(),
                "/api/certificates/" + c.getId() + "/download",
                c.getCreatedAt(), c.getUpdatedAt());
    }

    private PublicVerificationResponse invalidResponse(String message) {
        return new PublicVerificationResponse(
                false, "INVALID", null, null, null, null, null, null, null, null, null, message);
    }

    private LocalDate parseDate(String iso) {
        try {
            return StringUtils.hasText(iso) ? Instant.parse(iso).atZone(ZoneOffset.UTC).toLocalDate() : LocalDate.now(ZoneOffset.UTC);
        } catch (Exception ex) {
            return LocalDate.now(ZoneOffset.UTC);
        }
    }

    private String randomCode(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) sb.append(CODE_ALPHABET.charAt(RNG.nextInt(CODE_ALPHABET.length())));
        return sb.toString();
    }

    private String sha256(byte[] data) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)); }
        catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    private int clamp(int size) { return Math.min(Math.max(1, size), 100); }

    private <T> PageResponse<T> toPage(Page<T> p, String sort) {
        return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(),
                p.getTotalPages(), p.isFirst(), p.isLast(), sort);
    }
}
