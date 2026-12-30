package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.SubmissionGrade;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionGradeRepository extends JpaRepository<SubmissionGrade, String> {
    List<SubmissionGrade> findBySubmissionIdOrderByCreatedAtDesc(String submissionId);
}
