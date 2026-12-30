package com.learnsphere.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "course_completion_records")
public class CourseCompletionRecord {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false, unique = true)
    private Enrollment enrollment;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "student_id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String studentId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String courseId;

    @Column(name = "completed_lessons_count", nullable = false)
    private int completedLessonsCount;

    @Column(name = "total_lessons_count", nullable = false)
    private int totalLessonsCount;

    @Column(name = "completion_source", length = 64, nullable = false)
    private String completionSource;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Enrollment getEnrollment() { return enrollment; }
    public void setEnrollment(Enrollment enrollment) { this.enrollment = enrollment; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    public int getCompletedLessonsCount() { return completedLessonsCount; }
    public void setCompletedLessonsCount(int completedLessonsCount) { this.completedLessonsCount = completedLessonsCount; }
    public int getTotalLessonsCount() { return totalLessonsCount; }
    public void setTotalLessonsCount(int totalLessonsCount) { this.totalLessonsCount = totalLessonsCount; }
    public String getCompletionSource() { return completionSource; }
    public void setCompletionSource(String completionSource) { this.completionSource = completionSource; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
