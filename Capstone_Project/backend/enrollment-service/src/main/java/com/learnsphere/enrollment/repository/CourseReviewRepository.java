package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.CourseReview;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseReviewRepository extends JpaRepository<CourseReview, String> {

    Optional<CourseReview> findByCourseIdAndStudentId(String courseId, String studentId);

    Page<CourseReview> findByCourseIdAndActiveTrue(String courseId, Pageable pageable);

    @Query("""
            SELECT r FROM CourseReview r
            WHERE r.courseId = :courseId
              AND r.active = true
              AND (:rating IS NULL OR r.rating = :rating)
            """)
    Page<CourseReview> searchByCourse(
            @Param("courseId") String courseId,
            @Param("rating") Integer rating,
            Pageable pageable);

    @Query("""
            SELECT r FROM CourseReview r
            JOIN r.enrollment e
            WHERE e.instructorId = :instructorId
              AND r.active = true
              AND (:courseId IS NULL OR r.courseId = :courseId)
              AND (:rating IS NULL OR r.rating = :rating)
            """)
    Page<CourseReview> searchByInstructor(
            @Param("instructorId") String instructorId,
            @Param("courseId") String courseId,
            @Param("rating") Integer rating,
            Pageable pageable);

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM CourseReview r WHERE r.courseId = :courseId AND r.active = true")
    double averageRatingByCourse(@Param("courseId") String courseId);

    long countByCourseIdAndActiveTrue(String courseId);
    long countByActiveTrue();

    @Query("SELECT r.rating, COUNT(r) FROM CourseReview r WHERE r.courseId = :courseId AND r.active = true GROUP BY r.rating")
    List<Object[]> countDistributionByCourse(@Param("courseId") String courseId);
}
