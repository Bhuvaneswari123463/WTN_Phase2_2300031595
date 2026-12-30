package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.LessonProgress;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, String> {
    Optional<LessonProgress> findByEnrollmentIdAndLessonId(String enrollmentId, String lessonId);
    List<LessonProgress> findByEnrollmentIdOrderByUpdatedAtDesc(String enrollmentId);
    long countByEnrollmentIdAndCompletedTrue(String enrollmentId);
}
