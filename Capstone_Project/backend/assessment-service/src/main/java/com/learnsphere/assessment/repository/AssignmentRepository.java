package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.AssessmentEnums.AssessmentStatus;
import com.learnsphere.assessment.entity.Assignment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentRepository extends JpaRepository<Assignment, String> {
    List<Assignment> findByCourseIdOrderByCreatedAtAsc(String courseId);
    List<Assignment> findByCourseIdAndStatusOrderByCreatedAtAsc(String courseId, AssessmentStatus status);
    List<Assignment> findByInstructorIdOrderByUpdatedAtDesc(String instructorId);
    List<Assignment> findByCourseIdAndStatusNot(String courseId, AssessmentStatus status);
    long countByCourseIdAndStatusAndRequiredForCompletionTrue(String courseId, AssessmentStatus status);
}
