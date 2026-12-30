package com.learnsphere.content.repository;

import com.learnsphere.content.entity.Lesson;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonRepository extends JpaRepository<Lesson, String> {
    List<Lesson> findByCourseIdOrderBySectionIdAscPositionAsc(String courseId);
    List<Lesson> findBySectionIdOrderByPositionAsc(String sectionId);
    List<Lesson> findByCourseIdAndPublishedTrueOrderBySectionIdAscPositionAsc(String courseId);
    Optional<Lesson> findByIdAndCourseId(String id, String courseId);
    long countBySectionId(String sectionId);
    long countByCourseIdAndPublishedTrue(String courseId);
    long countByCourseIdAndPublishedTrueAndRequiredForCompletionTrue(String courseId);
}
