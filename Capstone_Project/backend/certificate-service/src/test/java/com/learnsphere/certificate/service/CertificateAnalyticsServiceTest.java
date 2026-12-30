package com.learnsphere.certificate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.learnsphere.certificate.dto.CertificateAnalyticsDtos.CertificateAnalyticsResponse;
import com.learnsphere.certificate.entity.Certificate;
import com.learnsphere.certificate.entity.Certificate.Status;
import com.learnsphere.certificate.exception.CertificateException;
import com.learnsphere.certificate.repository.CertificateRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class CertificateAnalyticsServiceTest {

    @Test
    void computesIssuedRevokedTrendsAndEnforcesCsvSecurity() {
        CertificateRepository repo = mock(CertificateRepository.class);

        Certificate c1 = new Certificate();
        c1.setId("1"); c1.setCertificateNumber("LS-2026-AAA"); c1.setStudentId("s1");
        c1.setStudentName("-Dash"); c1.setCourseId("c1"); c1.setCourseTitle("Java");
        c1.setInstructorName("Dr. Priya"); c1.setStatus(Status.ISSUED);
        c1.setIssuedAt(Instant.parse("2026-12-20T10:00:00Z"));

        Certificate c2 = new Certificate();
        c2.setId("2"); c2.setCertificateNumber("LS-2026-BBB"); c2.setStudentId("s2");
        c2.setStudentName("Rohan"); c2.setCourseId("c1"); c2.setCourseTitle("Java");
        c2.setInstructorName("Dr. Priya"); c2.setStatus(Status.REVOKED);
        c2.setIssuedAt(Instant.parse("2026-12-20T11:00:00Z"));
        c2.setRevokedAt(Instant.parse("2026-12-21T10:00:00Z"));

        when(repo.findAll()).thenReturn(List.of(c1, c2));

        CertificateAnalyticsService svc = new CertificateAnalyticsService(repo);
        CertificateAnalyticsResponse admin = svc.getAdminAnalytics(null, null);
        assertEquals(2, admin.totalCertificates());
        assertEquals(1, admin.issuedCount());
        assertEquals(1, admin.revokedCount());
        assertEquals(2, admin.issuanceTrend().size());

        String csv = svc.exportCsv("admin", "a1", "ADMIN", null, null);
        assertTrue(csv.contains("'-Dash"));

        assertThrows(CertificateException.class, () -> svc.exportCsv("admin", "s1", "STUDENT", null, null));
        assertThrows(CertificateException.class, () -> svc.getAdminAnalytics(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1)));
    }
}
