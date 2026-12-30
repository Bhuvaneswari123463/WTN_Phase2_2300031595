package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.QuizVersion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizVersionRepository extends JpaRepository<QuizVersion, String> {
    Optional<QuizVersion> findByQuizIdAndVersionNumber(String quizId, int versionNumber);
}
