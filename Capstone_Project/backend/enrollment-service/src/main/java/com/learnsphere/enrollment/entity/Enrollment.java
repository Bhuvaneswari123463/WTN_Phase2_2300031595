package com.learnsphere.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "enrollments")
public class Enrollment {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "student_id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String studentId;

    @Column(name = "student_name", length = 150, nullable = false)
    private String studentName;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String courseId;

    @Column(name = "course_title_snapshot", length = 180, nullable = false)
    private String courseTitleSnapshot;

    @Column(name = "course_slug_snapshot", length = 200)
    private String courseSlugSnapshot;

    @Column(name = "course_thumbnail_snapshot", length = 500)
    private String courseThumbnailSnapshot;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "instructor_id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String instructorId;

    @Column(name = "instructor_name_snapshot", length = 150, nullable = false)
    private String instructorNameSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 32, nullable = false)
    private EnrollmentStatus status;

    @Column(name = "completed_lessons_count", nullable = false)
    private int completedLessonsCount;

    @Column(name = "total_lessons_snapshot", nullable = false)
    private int totalLessonsSnapshot;

    @Column(name = "completed_assignments_count", nullable = false)
    private int completedAssignmentsCount;

    @Column(name = "total_assignments_snapshot", nullable = false)
    private int totalAssignmentsSnapshot;

    @Column(name = "completed_quizzes_count", nullable = false)
    private int completedQuizzesCount;

    @Column(name = "total_quizzes_snapshot", nullable = false)
    private int totalQuizzesSnapshot;

    @Column(name = "curriculum_version", nullable = false)
    private int curriculumVersion = 1;

    @Column(name = "assessments_synced", nullable = false)
    private boolean assessmentsSynced;

    @Column(name = "progress_percentage", precision = 5, scale = 2, nullable = false)
    private BigDecimal progressPercentage = BigDecimal.ZERO;

    @Column(name = "lesson_progress_percentage", precision = 5, scale = 2, nullable = false)
    private BigDecimal lessonProgressPercentage = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "last_accessed_lesson_id", length = 36, columnDefinition = "CHAR(36)")
    private String lastAccessedLessonId;

    @Column(name = "last_accessed_at")
    private Instant lastAccessedAt;

    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private Instant enrolledAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    public String getCourseTitleSnapshot() { return courseTitleSnapshot; }
    public void setCourseTitleSnapshot(String courseTitleSnapshot) { this.courseTitleSnapshot = courseTitleSnapshot; }
    public String getCourseSlugSnapshot() { return courseSlugSnapshot; }
    public void setCourseSlugSnapshot(String courseSlugSnapshot) { this.courseSlugSnapshot = courseSlugSnapshot; }
    public String getCourseThumbnailSnapshot() { return courseThumbnailSnapshot; }
    public void setCourseThumbnailSnapshot(String courseThumbnailSnapshot) { this.courseThumbnailSnapshot = courseThumbnailSnapshot; }
    public String getInstructorId() { return instructorId; }
    public void setInstructorId(String instructorId) { this.instructorId = instructorId; }
    public String getInstructorNameSnapshot() { return instructorNameSnapshot; }
    public void setInstructorNameSnapshot(String instructorNameSnapshot) { this.instructorNameSnapshot = instructorNameSnapshot; }
    public EnrollmentStatus getStatus() { return status; }
    public void setStatus(EnrollmentStatus status) { this.status = status; }
    public int getCompletedLessonsCount() { return completedLessonsCount; }
    public void setCompletedLessonsCount(int completedLessonsCount) { this.completedLessonsCount = completedLessonsCount; }
    public int getTotalLessonsSnapshot() { return totalLessonsSnapshot; }
    public void setTotalLessonsSnapshot(int totalLessonsSnapshot) { this.totalLessonsSnapshot = totalLessonsSnapshot; }
    public int getCompletedAssignmentsCount() { return completedAssignmentsCount; }
    public void setCompletedAssignmentsCount(int completedAssignmentsCount) { this.completedAssignmentsCount = completedAssignmentsCount; }
    public int getTotalAssignmentsSnapshot() { return totalAssignmentsSnapshot; }
    public void setTotalAssignmentsSnapshot(int totalAssignmentsSnapshot) { this.totalAssignmentsSnapshot = totalAssignmentsSnapshot; }
    public int getCompletedQuizzesCount() { return completedQuizzesCount; }
    public void setCompletedQuizzesCount(int completedQuizzesCount) { this.completedQuizzesCount = completedQuizzesCount; }
    public int getTotalQuizzesSnapshot() { return totalQuizzesSnapshot; }
    public void setTotalQuizzesSnapshot(int totalQuizzesSnapshot) { this.totalQuizzesSnapshot = totalQuizzesSnapshot; }
    public int getCurriculumVersion() { return curriculumVersion; }
    public void setCurriculumVersion(int curriculumVersion) { this.curriculumVersion = curriculumVersion; }
    public boolean isAssessmentsSynced() { return assessmentsSynced; }
    public void setAssessmentsSynced(boolean assessmentsSynced) { this.assessmentsSynced = assessmentsSynced; }
    public BigDecimal getProgressPercentage() { return progressPercentage; }
    public void setProgressPercentage(BigDecimal progressPercentage) { this.progressPercentage = progressPercentage; }
    public BigDecimal getLessonProgressPercentage() { return lessonProgressPercentage; }
    public void setLessonProgressPercentage(BigDecimal lessonProgressPercentage) { this.lessonProgressPercentage = lessonProgressPercentage; }
    public String getLastAccessedLessonId() { return lastAccessedLessonId; }
    public void setLastAccessedLessonId(String lastAccessedLessonId) { this.lastAccessedLessonId = lastAccessedLessonId; }
    public Instant getLastAccessedAt() { return lastAccessedAt; }
    public void setLastAccessedAt(Instant lastAccessedAt) { this.lastAccessedAt = lastAccessedAt; }
    public Instant getEnrolledAt() { return enrolledAt; }
    public void setEnrolledAt(Instant enrolledAt) { this.enrolledAt = enrolledAt; }
    public Instant getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(Instant cancelledAt) { this.cancelledAt = cancelledAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public long getVersion() { return version; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
