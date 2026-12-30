package com.learnsphere.course.repository;

import com.learnsphere.course.entity.CourseSection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseSectionRepository extends JpaRepository<CourseSection, String> {

    List<CourseSection> findByCourseIdOrderByPositionAsc(String courseId);

    Optional<CourseSection> findByIdAndCourseId(String id, String courseId);

    long countByCourseId(String courseId);

    boolean existsByIdAndCourseId(String id, String courseId);
}
