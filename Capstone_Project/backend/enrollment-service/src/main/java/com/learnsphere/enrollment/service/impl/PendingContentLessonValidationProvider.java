package com.learnsphere.enrollment.service.impl;

import com.learnsphere.enrollment.service.LessonValidationProvider;

/**
 * Retired Phase 4 stub retained only as reference documentation; no longer registered as a Spring bean
 * now that ProjectedLessonValidationProvider handles live Phase 5 ContentService projections.
 */
public class PendingContentLessonValidationProvider implements LessonValidationProvider {

    @Override
    public LessonValidationResult validateLesson(String courseId, String lessonId) {
        return new LessonValidationResult(
                false,
                false,
                0,
                "Lesson validation is pending ContentService lesson catalog integration (Phase 5). Arbitrary lesson IDs cannot be marked complete."
        );
    }

    @Override
    public boolean isContentCatalogReady() {
        return false;
    }
}
