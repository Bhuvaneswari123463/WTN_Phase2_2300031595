package com.learnsphere.course.repository;

import com.learnsphere.course.entity.CourseLearningOutcome;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseLearningOutcomeRepository extends JpaRepository<CourseLearningOutcome, String> {

    List<CourseLearningOutcome> findByCourseIdOrderByPositionAsc(String courseId);

    void deleteByCourseId(String courseId);

    long countByCourseId(String courseId);
}
