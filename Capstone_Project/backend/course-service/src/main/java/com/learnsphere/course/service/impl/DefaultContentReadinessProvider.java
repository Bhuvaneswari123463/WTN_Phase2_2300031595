package com.learnsphere.course.service.impl;

import com.learnsphere.course.dto.response.PublicationReadinessResponse;
import com.learnsphere.course.entity.Course;
import com.learnsphere.course.repository.CourseRepository;
import com.learnsphere.course.service.ContentReadinessProvider;
import org.springframework.stereotype.Component;

/**
 * Evaluates course learning-material readiness from the local projection
 * pushed one-way by ContentService (zero circular synchronous dependency).
 */
@Component
public class DefaultContentReadinessProvider implements ContentReadinessProvider {

    private final CourseRepository courseRepository;

    public DefaultContentReadinessProvider(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Override
    public PublicationReadinessResponse.CheckItem evaluate(String courseId) {
        Course course = courseRepository.findById(courseId).orElse(null);
        if (course == null) {
            return new PublicationReadinessResponse.CheckItem(
                    "CONTENT_READINESS", "At least one published lesson", false, "Course not found");
        }
        boolean ready = course.isContentReady() && course.getPublishedLessonCount() > 0;
        String detail = ready
                ? course.getPublishedLessonCount() + " published lesson(s) ready"
                : "Requires at least one published lesson synced from ContentService ("
                        + course.getPublishedLessonCount() + " published)";
        return new PublicationReadinessResponse.CheckItem(
                "CONTENT_READINESS", "At least one published lesson", ready, detail);
    }
}
