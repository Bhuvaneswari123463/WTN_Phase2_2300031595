package com.learnsphere.enrollment.service.impl;

import com.learnsphere.enrollment.entity.CourseLessonRegistry;
import com.learnsphere.enrollment.repository.CourseLessonRegistryRepository;
import com.learnsphere.enrollment.service.LessonValidationProvider;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Real Phase 5 lesson validator backed by the local course_lesson_registry projection
 * pushed one-way by ContentService (zero circular synchronous dependencies).
 */
@Component
public class ProjectedLessonValidationProvider implements LessonValidationProvider {

    private final CourseLessonRegistryRepository registryRepository;

    public ProjectedLessonValidationProvider(CourseLessonRegistryRepository registryRepository) {
        this.registryRepository = registryRepository;
    }

    @Override
    public LessonValidationResult validateLesson(String courseId, String lessonId) {
        long totalPublished = registryRepository.countByCourseIdAndPublishedTrue(courseId);
        if (totalPublished == 0) {
            return new LessonValidationResult(
                    false,
                    false,
                    0,
                    "No published lessons have been synced from ContentService for this course yet"
            );
        }
        Optional<CourseLessonRegistry> entry = registryRepository.findByLessonIdAndCourseId(lessonId, courseId);
        if (entry.isEmpty() || !entry.get().isPublished()) {
            return new LessonValidationResult(
                    true,
                    false,
                    (int) registryRepository.countByCourseIdAndPublishedTrueAndRequiredForCompletionTrue(courseId),
                    "Lesson does not exist or is not published in this course"
            );
        }
        int requiredTotal = (int) registryRepository.countByCourseIdAndPublishedTrueAndRequiredForCompletionTrue(courseId);
        return new LessonValidationResult(true, true, requiredTotal, null);
    }

    @Override
    public boolean isContentCatalogReady() {
        return registryRepository.count() > 0;
    }
}
