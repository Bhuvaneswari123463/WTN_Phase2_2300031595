package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.CourseLessonRegistry;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseLessonRegistryRepository extends JpaRepository<CourseLessonRegistry, String> {
    List<CourseLessonRegistry> findByCourseId(String courseId);
    Optional<CourseLessonRegistry> findByLessonIdAndCourseId(String lessonId, String courseId);
    long countByCourseIdAndPublishedTrueAndRequiredForCompletionTrue(String courseId);
    long countByCourseIdAndPublishedTrue(String courseId);
    void deleteByCourseId(String courseId);
}
