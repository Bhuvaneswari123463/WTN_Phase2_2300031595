package com.learnsphere.enrollment.service;

/**
 * Integration contract for validating lesson IDs and mandatory lesson totals
 * against the future ContentService lesson catalog (Phase 5).
 * Implementations must never fabricate lessons or accept arbitrary IDs.
 */
public interface LessonValidationProvider {

    LessonValidationResult validateLesson(String courseId, String lessonId);

    boolean isContentCatalogReady();

    record LessonValidationResult(
            boolean catalogReady,
            boolean validLesson,
            int totalRequiredLessons,
            String reason
    ) {
    }
}
