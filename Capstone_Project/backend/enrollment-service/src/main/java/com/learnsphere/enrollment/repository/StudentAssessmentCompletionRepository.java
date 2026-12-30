package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.StudentAssessmentCompletion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentAssessmentCompletionRepository extends JpaRepository<StudentAssessmentCompletion, String> {
    List<StudentAssessmentCompletion> findByEnrollmentId(String enrollmentId);
    Optional<StudentAssessmentCompletion> findByEnrollmentIdAndAssessmentId(String enrollmentId, String assessmentId);
}
