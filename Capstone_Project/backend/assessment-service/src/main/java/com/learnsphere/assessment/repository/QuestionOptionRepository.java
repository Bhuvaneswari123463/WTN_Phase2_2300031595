package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.QuestionOption;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionOptionRepository extends JpaRepository<QuestionOption, String> {
    List<QuestionOption> findByQuestionIdOrderByPositionAsc(String questionId);
    void deleteByQuestionId(String questionId);
}
