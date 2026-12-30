package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.QuizQuestion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizQuestionRepository extends JpaRepository<QuizQuestion, String> {
    List<QuizQuestion> findByQuizIdOrderByPositionAsc(String quizId);
    long countByQuizId(String quizId);
}
