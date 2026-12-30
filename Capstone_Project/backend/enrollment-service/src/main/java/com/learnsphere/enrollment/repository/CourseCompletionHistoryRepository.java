package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.CourseCompletionHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseCompletionHistoryRepository extends JpaRepository<CourseCompletionHistory, String> {
    List<CourseCompletionHistory> findByEnrollmentIdOrderByCreatedAtDesc(String enrollmentId);
}
