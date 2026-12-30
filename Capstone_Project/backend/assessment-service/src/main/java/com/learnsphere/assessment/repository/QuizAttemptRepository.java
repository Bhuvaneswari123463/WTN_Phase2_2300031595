package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.AssessmentEnums.AttemptStatus;
import com.learnsphere.assessment.entity.QuizAttempt;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, String> {
    List<QuizAttempt> findByQuizIdAndStudentIdOrderByAttemptNumberDesc(String quizId, String studentId);
    Optional<QuizAttempt> findFirstByQuizIdAndStudentIdAndStatusOrderByAttemptNumberDesc(
            String quizId, String studentId, AttemptStatus status);
    long countByQuizIdAndStudentId(String quizId, String studentId);
    boolean existsByQuizIdAndStudentIdAndPassedTrue(String quizId, String studentId);
    List<QuizAttempt> findByQuizIdOrderByStartedAtDesc(String quizId);
    List<QuizAttempt> findByCourseIdAndStudentIdOrderByStartedAtDesc(String courseId, String studentId);
}
