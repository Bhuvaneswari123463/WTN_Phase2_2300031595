package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.Enrollment;
import com.learnsphere.enrollment.entity.EnrollmentStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnrollmentRepository extends JpaRepository<Enrollment, String> {

    Optional<Enrollment> findByStudentIdAndCourseId(String studentId, String courseId);

    boolean existsByStudentIdAndCourseIdAndStatusIn(
            String studentId, String courseId, java.util.Collection<EnrollmentStatus> statuses);

    java.util.List<Enrollment> findByCourseIdAndStatusIn(
            String courseId, java.util.Collection<EnrollmentStatus> statuses);

    @Query("""
            SELECT e FROM Enrollment e
            WHERE e.studentId = :studentId
              AND (:status IS NULL OR e.status = :status)
              AND (:q IS NULL OR LOWER(e.courseTitleSnapshot) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(e.instructorNameSnapshot) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Enrollment> searchByStudent(
            @Param("studentId") String studentId,
            @Param("status") EnrollmentStatus status,
            @Param("q") String q,
            Pageable pageable);

    @Query("""
            SELECT e FROM Enrollment e
            WHERE e.courseId = :courseId
              AND (:status IS NULL OR e.status = :status)
              AND (:q IS NULL OR LOWER(e.studentName) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Enrollment> searchByCourse(
            @Param("courseId") String courseId,
            @Param("status") EnrollmentStatus status,
            @Param("q") String q,
            Pageable pageable);

    @Query("""
            SELECT e FROM Enrollment e
            WHERE (:status IS NULL OR e.status = :status)
              AND (:q IS NULL OR LOWER(e.studentName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(e.courseTitleSnapshot) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(e.instructorNameSnapshot) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Enrollment> searchAdmin(
            @Param("status") EnrollmentStatus status,
            @Param("q") String q,
            Pageable pageable);

    long countByCourseId(String courseId);
    long countByCourseIdAndStatus(String courseId, EnrollmentStatus status);
    long countByInstructorId(String instructorId);
    long countByInstructorIdAndStatus(String instructorId, EnrollmentStatus status);
    long countByStatus(EnrollmentStatus status);

    @Query("SELECT COALESCE(AVG(e.progressPercentage), 0) FROM Enrollment e WHERE e.courseId = :courseId AND e.status IN ('ACTIVE', 'COMPLETED')")
    double averageProgressByCourse(@Param("courseId") String courseId);
}
