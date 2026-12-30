package com.learnsphere.course.repository;

import com.learnsphere.course.entity.Course;
import com.learnsphere.course.entity.CourseDifficulty;
import com.learnsphere.course.entity.CourseStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, String> {

    Optional<Course> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, String id);

    boolean existsByCategoryId(String categoryId);

    @Query("""
            SELECT c FROM Course c
            WHERE (:status IS NULL OR c.status = :status)
              AND (:categoryId IS NULL OR c.category.id = :categoryId)
              AND (:difficulty IS NULL OR c.difficulty = :difficulty)
              AND (:language IS NULL OR LOWER(c.language) = LOWER(:language))
              AND (:instructorId IS NULL OR c.instructorId = :instructorId)
              AND (:q IS NULL
                   OR LOWER(c.title) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(c.description) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(c.instructorName) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Course> search(
            @Param("status") CourseStatus status,
            @Param("categoryId") String categoryId,
            @Param("difficulty") CourseDifficulty difficulty,
            @Param("language") String language,
            @Param("instructorId") String instructorId,
            @Param("q") String q,
            Pageable pageable
    );
}
