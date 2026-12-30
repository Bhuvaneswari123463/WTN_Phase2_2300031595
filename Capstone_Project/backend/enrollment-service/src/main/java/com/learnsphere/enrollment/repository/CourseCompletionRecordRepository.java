package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.CourseCompletionRecord;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseCompletionRecordRepository extends JpaRepository<CourseCompletionRecord, String> {
    Optional<CourseCompletionRecord> findByEnrollmentId(String enrollmentId);
}
