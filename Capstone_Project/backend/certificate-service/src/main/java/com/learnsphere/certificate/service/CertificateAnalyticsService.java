package com.learnsphere.certificate.service;

import com.learnsphere.certificate.dto.CertificateAnalyticsDtos.CertificateAnalyticsResponse;
import com.learnsphere.certificate.dto.CertificateAnalyticsDtos.DailyTrendPoint;
import com.learnsphere.certificate.dto.CertificateAnalyticsDtos.NamedCount;
import com.learnsphere.certificate.dto.CertificateAnalyticsDtos.RecentCertificateItem;
import com.learnsphere.certificate.entity.Certificate;
import com.learnsphere.certificate.entity.Certificate.Status;
import com.learnsphere.certificate.exception.CertificateException;
import com.learnsphere.certificate.repository.CertificateRepository;
import com.learnsphere.certificate.util.CsvExportUtil;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CertificateAnalyticsService {

    private final CertificateRepository certRepo;

    public CertificateAnalyticsService(CertificateRepository certRepo) {
        this.certRepo = certRepo;
    }

    @Transactional(readOnly = true)
    public CertificateAnalyticsResponse getStudentAnalytics(String studentId, LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        List<Certificate> filtered = filter(studentId, startDate, endDate);
        return build(filtered, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public CertificateAnalyticsResponse getAdminAnalytics(LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        List<Certificate> filtered = filter(null, startDate, endDate);
        return build(filtered, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public String exportCsv(String scope, String actorId, String role, LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        String studentFilter = switch (scope.toLowerCase()) {
            case "me" -> {
                if (!"STUDENT".equals(role)) {
                    throw new CertificateException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only students can export personal certificate analytics");
                }
                yield actorId;
            }
            case "admin" -> {
                if (!"ADMIN".equals(role)) {
                    throw new CertificateException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only administrators can export platform certificate analytics");
                }
                yield null;
            }
            default -> throw new CertificateException(HttpStatus.BAD_REQUEST, "INVALID_SCOPE", "Supported export scopes: me, admin");
        };

        List<Certificate> rows = filter(studentFilter, startDate, endDate);
        List<List<?>> csvRows = new ArrayList<>();
        for (Certificate c : rows) {
            csvRows.add(List.of(
                    c.getCertificateNumber(), c.getStudentName(), c.getCourseTitle(),
                    c.getInstructorName(), c.getStatus().name(),
                    c.getCompletionDate() != null ? c.getCompletionDate().toString() : "",
                    c.getIssuedAt() != null ? c.getIssuedAt().toString() : "",
                    c.getRevokedAt() != null ? c.getRevokedAt().toString() : ""
            ));
        }
        return CsvExportUtil.toCsv(
                List.of("Certificate Number", "Student Name", "Course Title", "Instructor Name",
                        "Status", "Completion Date", "Issued At", "Revoked At"),
                csvRows
        );
    }

    private List<Certificate> filter(String studentId, LocalDate startDate, LocalDate endDate) {
        Instant from = startDate != null ? startDate.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant to = endDate != null ? endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        return certRepo.findAll().stream()
                .filter(c -> studentId == null || studentId.equals(c.getStudentId()))
                .filter(c -> inRange(c.getIssuedAt(), from, to))
                .sorted(Comparator.comparing(Certificate::getIssuedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private CertificateAnalyticsResponse build(List<Certificate> certs, LocalDate startDate, LocalDate endDate) {
        long issued = 0, revoked = 0;
        Map<String, long[]> trendMap = new TreeMap<>();

        for (Certificate c : certs) {
            if (c.getStatus() == Status.ISSUED) issued++;
            else if (c.getStatus() == Status.REVOKED) revoked++;

            if (c.getIssuedAt() != null) {
                String day = c.getIssuedAt().atZone(ZoneOffset.UTC).toLocalDate().toString();
                trendMap.computeIfAbsent(day, k -> new long[2])[0]++;
            }
            if (c.getRevokedAt() != null) {
                String day = c.getRevokedAt().atZone(ZoneOffset.UTC).toLocalDate().toString();
                trendMap.computeIfAbsent(day, k -> new long[2])[1]++;
            }
        }

        List<DailyTrendPoint> trend = trendMap.entrySet().stream()
                .map(e -> new DailyTrendPoint(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .toList();
        List<RecentCertificateItem> recent = certs.stream()
                .limit(10)
                .map(c -> new RecentCertificateItem(
                        c.getId(), c.getCertificateNumber(), c.getStudentName(),
                        c.getCourseId(), c.getCourseTitle(), c.getStatus().name(),
                        c.getIssuedAt() != null ? c.getIssuedAt().toString() : null
                ))
                .toList();

        return new CertificateAnalyticsResponse(
                certs.size(), issued, revoked,
                List.of(
                        new NamedCount("ISSUED", issued),
                        new NamedCount("REVOKED", revoked)
                ),
                trend, recent,
                startDate != null ? startDate.toString() : null,
                endDate != null ? endDate.toString() : null
        );
    }

    private void validateRange(LocalDate start, LocalDate end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new CertificateException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "startDate must not be after endDate");
        }
    }

    private boolean inRange(Instant ts, Instant from, Instant to) {
        if (ts == null) return from == null && to == null;
        if (from != null && ts.isBefore(from)) return false;
        if (to != null && !ts.isBefore(to)) return false;
        return true;
    }
}
