package com.learnsphere.user.dto.response;

import java.util.List;

public record UserAnalyticsResponse(
        long totalUsers,
        long studentsCount,
        long instructorsCount,
        long adminsCount,
        long activeUsersCount,
        long inactiveUsersCount,
        long pendingInstructorApprovals,
        long approvedInstructors,
        long rejectedInstructors,
        List<NamedCount> roleDistribution,
        List<NamedCount> statusDistribution,
        List<NamedCount> instructorApprovalDistribution,
        List<DailyTrendPoint> registrationTrend,
        String startDate,
        String endDate
) {
    public record NamedCount(String label, long value) {}
    public record DailyTrendPoint(String date, long count) {}
}
