package com.learnsphere.course.dto.response;

import java.util.List;

public record PublicationReadinessResponse(
        String courseId,
        boolean ready,
        boolean contentIntegrationActive,
        List<CheckItem> checks
) {
    public record CheckItem(String code, String label, boolean passed, String detail) {
    }
}
