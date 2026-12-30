package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.QuizAttemptAnswer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizAttemptAnswerRepository extends JpaRepository<QuizAttemptAnswer, String> {
    List<QuizAttemptAnswer> findByAttemptId(String attemptId);
    Optional<QuizAttemptAnswer> findByAttemptIdAndQuestionId(String attemptId, String questionId);
}
