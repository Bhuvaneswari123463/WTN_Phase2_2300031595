package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.AssessmentEnums.AssessmentStatus;
import com.learnsphere.assessment.entity.Quiz;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizRepository extends JpaRepository<Quiz, String> {
    List<Quiz> findByCourseIdOrderByCreatedAtAsc(String courseId);
    List<Quiz> findByCourseIdAndStatusOrderByCreatedAtAsc(String courseId, AssessmentStatus status);
    List<Quiz> findByInstructorIdOrderByUpdatedAtDesc(String instructorId);
    long countByCourseIdAndStatusAndRequiredForCompletionTrue(String courseId, AssessmentStatus status);
}
