package com.learnsphere.certificate.dto;

import java.util.List;

public final class CertificateAnalyticsDtos {

    private CertificateAnalyticsDtos() {}

    public record NamedCount(String label, long value) {}
    public record DailyTrendPoint(String date, long issued, long revoked) {}
    public record RecentCertificateItem(
            String id,
            String certificateNumber,
            String studentName,
            String courseId,
            String courseTitle,
            String status,
            String issuedAt
    ) {}

    public record CertificateAnalyticsResponse(
            long totalCertificates,
            long issuedCount,
            long revokedCount,
            List<NamedCount> statusDistribution,
            List<DailyTrendPoint> issuanceTrend,
            List<RecentCertificateItem> recentCertificates,
            String startDate,
            String endDate
    ) {}
}
