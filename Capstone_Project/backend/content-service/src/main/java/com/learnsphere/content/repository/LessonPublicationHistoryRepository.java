package com.learnsphere.content.repository;

import com.learnsphere.content.entity.LessonPublicationHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonPublicationHistoryRepository extends JpaRepository<LessonPublicationHistory, String> {
    List<LessonPublicationHistory> findByLessonIdOrderByCreatedAtDesc(String lessonId);
}
