package com.learnsphere.course.repository;

import com.learnsphere.course.entity.CoursePublicationHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoursePublicationHistoryRepository extends JpaRepository<CoursePublicationHistory, String> {

    List<CoursePublicationHistory> findByCourseIdOrderByCreatedAtDesc(String courseId);
}
