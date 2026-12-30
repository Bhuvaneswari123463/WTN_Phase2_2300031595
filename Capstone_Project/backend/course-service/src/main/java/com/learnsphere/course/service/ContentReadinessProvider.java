package com.learnsphere.course.service;

import com.learnsphere.course.dto.response.PublicationReadinessResponse;

/**
 * Extension point for future ContentService publication readiness checks.
 * Avoids circular synchronous dependencies (CourseService never calls ContentService directly).
 */
public interface ContentReadinessProvider {

    PublicationReadinessResponse.CheckItem evaluate(String courseId);
}
