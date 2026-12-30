package com.learnsphere.content.repository;

import com.learnsphere.content.entity.LessonMaterial;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonMaterialRepository extends JpaRepository<LessonMaterial, String> {
    List<LessonMaterial> findByLessonIdOrderByDisplayOrderAsc(String lessonId);
    Optional<LessonMaterial> findByAssetId(String assetId);
    long countByLessonId(String lessonId);
}
