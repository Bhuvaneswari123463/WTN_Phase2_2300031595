package com.learnsphere.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "student_assessment_completions")
public class StudentAssessmentCompletion {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, columnDefinition = "CHAR(36)")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private Enrollment enrollment;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "student_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String studentId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String courseId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "assessment_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String assessmentId;

    @Column(name = "assessment_type", nullable = false, length = 16)
    private String assessmentType;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "passed", nullable = false)
    private boolean passed;

    @Column(name = "score_percentage", precision = 5, scale = 2)
    private BigDecimal scorePercentage;

    @Column(name = "best_score_percentage", precision = 5, scale = 2)
    private BigDecimal bestScorePercentage;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "source_version", nullable = false)
    private long sourceVersion;

    @Column(name = "passed_at")
    private Instant passedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Enrollment getEnrollment() { return enrollment; }
    public void setEnrollment(Enrollment enrollment) { this.enrollment = enrollment; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    public String getAssessmentId() { return assessmentId; }
    public void setAssessmentId(String assessmentId) { this.assessmentId = assessmentId; }
    public String getAssessmentType() { return assessmentType; }
    public void setAssessmentType(String assessmentType) { this.assessmentType = assessmentType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isPassed() { return passed; }
    public void setPassed(boolean passed) { this.passed = passed; }
    public BigDecimal getScorePercentage() { return scorePercentage; }
    public void setScorePercentage(BigDecimal scorePercentage) { this.scorePercentage = scorePercentage; }
    public BigDecimal getBestScorePercentage() { return bestScorePercentage; }
    public void setBestScorePercentage(BigDecimal bestScorePercentage) { this.bestScorePercentage = bestScorePercentage; }
    public int getAttemptCount() { return attemptCount; }
    public void setAttemptCount(int attemptCount) { this.attemptCount = attemptCount; }
    public long getSourceVersion() { return sourceVersion; }
    public void setSourceVersion(long sourceVersion) { this.sourceVersion = sourceVersion; }
    public Instant getPassedAt() { return passedAt; }
    public void setPassedAt(Instant passedAt) { this.passedAt = passedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
