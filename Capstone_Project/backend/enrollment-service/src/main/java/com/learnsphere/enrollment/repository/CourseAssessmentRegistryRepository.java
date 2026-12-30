package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.CourseAssessmentRegistry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseAssessmentRegistryRepository extends JpaRepository<CourseAssessmentRegistry, String> {
    List<CourseAssessmentRegistry> findByCourseId(String courseId);
    void deleteByCourseId(String courseId);
}
