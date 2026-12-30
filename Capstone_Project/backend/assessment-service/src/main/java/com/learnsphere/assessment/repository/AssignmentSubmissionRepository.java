package com.learnsphere.assessment.repository;

import com.learnsphere.assessment.entity.AssessmentEnums.SubmissionStatus;
import com.learnsphere.assessment.entity.AssignmentSubmission;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, String> {
    List<AssignmentSubmission> findByAssignmentIdAndStudentIdOrderByAttemptNumberDesc(String assignmentId, String studentId);
    Optional<AssignmentSubmission> findTopByAssignmentIdAndStudentIdOrderByAttemptNumberDesc(String assignmentId, String studentId);
    long countByAssignmentIdAndStudentId(String assignmentId, String studentId);
    long countByAssignmentId(String assignmentId);
    long countByAssignmentIdAndStatus(String assignmentId, SubmissionStatus status);
    long countByAssignmentIdAndPassedTrue(String assignmentId);
    boolean existsByAssignmentId(String assignmentId);
    boolean existsByAssignmentIdAndStudentIdAndPassedTrue(String assignmentId, String studentId);
    List<AssignmentSubmission> findByCourseIdAndStudentIdOrderBySubmittedAtDesc(String courseId, String studentId);

    @Query("""
        SELECT s FROM AssignmentSubmission s
        WHERE s.assignment.id = :assignmentId
          AND (:status IS NULL OR s.status = :status)
          AND (:q IS NULL OR LOWER(s.studentName) LIKE LOWER(CONCAT('%', :q, '%')))
    """)
    Page<AssignmentSubmission> searchByAssignment(
            @Param("assignmentId") String assignmentId,
            @Param("status") SubmissionStatus status,
            @Param("q") String q,
            Pageable pageable);

    @Query("""
        SELECT COUNT(s) FROM AssignmentSubmission s
        WHERE s.assignment.instructorId = :instructorId
          AND s.status IN ('SUBMITTED', 'LATE_SUBMITTED')
    """)
    long countPendingGradingByInstructor(@Param("instructorId") String instructorId);

    @Query("""
        SELECT COUNT(s) FROM AssignmentSubmission s
        WHERE s.courseId = :courseId
          AND s.status IN ('SUBMITTED', 'LATE_SUBMITTED')
    """)
    long countPendingGradingByCourse(@Param("courseId") String courseId);
}
