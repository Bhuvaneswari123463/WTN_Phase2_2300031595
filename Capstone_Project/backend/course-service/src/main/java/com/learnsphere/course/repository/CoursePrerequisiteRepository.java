package com.learnsphere.course.repository;

import com.learnsphere.course.entity.CoursePrerequisite;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoursePrerequisiteRepository extends JpaRepository<CoursePrerequisite, String> {

    List<CoursePrerequisite> findByCourseIdOrderByPositionAsc(String courseId);

    void deleteByCourseId(String courseId);
}
