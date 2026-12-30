package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.EnrollmentStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentStatusHistoryRepository extends JpaRepository<EnrollmentStatusHistory, String> {
    List<EnrollmentStatusHistory> findByEnrollmentIdOrderByCreatedAtDesc(String enrollmentId);
}
