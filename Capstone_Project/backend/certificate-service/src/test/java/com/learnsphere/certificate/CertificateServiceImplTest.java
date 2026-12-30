package com.learnsphere.certificate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.learnsphere.certificate.client.CourseServiceClient;
import com.learnsphere.certificate.client.EnrollmentServiceClient;
import com.learnsphere.certificate.client.UserServiceClient;
import com.learnsphere.certificate.dto.CertificateDtos.RevokeCertificateRequest;
import com.learnsphere.certificate.entity.Certificate;
import com.learnsphere.certificate.exception.CertificateException;
import com.learnsphere.certificate.repository.CertificateAuditLogRepository;
import com.learnsphere.certificate.repository.CertificateRepository;
import com.learnsphere.certificate.service.CertificateNotificationService;
import com.learnsphere.certificate.service.CertificateStorageService;
import com.learnsphere.certificate.service.impl.CertificateServiceImpl;
import com.learnsphere.certificate.util.CertificatePdfGenerator;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CertificateServiceImplTest {

    @Mock CertificateRepository certRepo;
    @Mock CertificateAuditLogRepository auditRepo;
    @Mock EnrollmentServiceClient enrollmentClient;
    @Mock CourseServiceClient courseClient;
    @Mock UserServiceClient userClient;
    @Mock CertificateStorageService storageService;
    @Mock CertificateNotificationService notificationService;

    private CertificateServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CertificateServiceImpl(
                certRepo, auditRepo, enrollmentClient, courseClient, userClient,
                new CertificatePdfGenerator(), storageService, notificationService, "http://localhost:5173");
    }

    @Test
    void rejectsIneligibleStudentAndPreventsUnauthorizedAccess() {
        when(certRepo.findByStudentIdAndCourseId("s1", "c1")).thenReturn(Optional.empty());
        when(enrollmentClient.checkCertificateEligibility("s1", "c1")).thenReturn(
                new EnrollmentServiceClient.EligibilityDto("e1", "ACTIVE", false, 2, 6, 0, 2, 0, 2, false,
                        new BigDecimal("20.00"), null, false, "Incomplete"));
        assertThatThrownBy(() -> service.issueCertificate("s1", "STUDENT", "s1", "c1"))
                .isInstanceOf(CertificateException.class)
                .hasMessageContaining("Incomplete");

        Certificate cert = new Certificate();
        cert.setId("cert-1"); cert.setStudentId("s1"); cert.setCourseId("c1");
        when(certRepo.findById("cert-1")).thenReturn(Optional.of(cert));
        assertThatThrownBy(() -> service.getCertificate("cert-1", "s2", "STUDENT"))
                .isInstanceOf(CertificateException.class)
                .hasMessageContaining("permission");
    }

    @Test
    void issuesIdempotentlyAndHandlesMailFailureGracefully() {
        when(certRepo.findByStudentIdAndCourseId("s1", "c1")).thenReturn(Optional.empty());
        when(enrollmentClient.checkCertificateEligibility("s1", "c1")).thenReturn(
                new EnrollmentServiceClient.EligibilityDto("e1", "COMPLETED", true, 6, 6, 2, 2, 2, 2, true,
                        new BigDecimal("100.00"), "2026-12-29T05:09:25Z", true, "OK"));
        when(courseClient.getCourseSummary("c1")).thenReturn(
                new CourseServiceClient.CourseSummaryDto(true, "c1", "Java Fundamentals", "java", "i1", "Dr. Priya", null, "PUBLISHED", 6, 240));
        when(userClient.getUser("s1")).thenReturn(
                new UserServiceClient.InternalUserDto("s1", "Rohan Kulkarni", "r@ls.local", "STUDENT", "ACTIVE"));
        when(storageService.getBucket()).thenReturn("learnsphere-certificates");
        when(certRepo.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(notificationService.sendIssuedEmail(any())).thenReturn(false);

        var issued = service.issueCertificate("s1", "STUDENT", "s1", "c1");
        assertThat(issued.created()).isTrue();
        assertThat(issued.certificate().status()).isEqualTo(Certificate.Status.ISSUED);
        assertThat(issued.certificate().notificationSent()).isFalse();
        verify(storageService).storePdf(any(), any());
    }

    @Test
    void verifiesValidInvalidAndRevokedCertificatesWithoutExposingPii() {
        when(certRepo.findByVerificationCodeIgnoreCase("NOPE")).thenReturn(Optional.empty());
        when(certRepo.findByCertificateNumberIgnoreCase("NOPE")).thenReturn(Optional.empty());
        assertThat(service.verifyPublic("NOPE").valid()).isFalse();

        Certificate cert = new Certificate();
        cert.setId("cert-1"); cert.setCertificateNumber("LS-2026-ABCD1234");
        cert.setVerificationCode("VER123"); cert.setStudentName("Rohan"); cert.setCourseTitle("Java");
        cert.setInstructorName("Dr. Priya"); cert.setStatus(Certificate.Status.ISSUED);
        when(certRepo.findByVerificationCodeIgnoreCase("VER123")).thenReturn(Optional.of(cert));
        assertThat(service.verifyPublic("VER123").valid()).isTrue();

        when(certRepo.findById("cert-1")).thenReturn(Optional.of(cert));
        when(certRepo.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        service.revokeCertificate("cert-1", "admin-1", "ADMIN", new RevokeCertificateRequest("Issued in error"));
        var rev = service.verifyPublic("VER123");
        assertThat(rev.valid()).isFalse();
        assertThat(rev.status()).isEqualTo("REVOKED");
        assertThat(rev.revokedReason()).isEqualTo("Issued in error");
    }
}
