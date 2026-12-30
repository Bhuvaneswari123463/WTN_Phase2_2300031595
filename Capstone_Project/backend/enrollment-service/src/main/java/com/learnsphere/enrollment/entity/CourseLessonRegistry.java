package com.learnsphere.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "course_lesson_registry")
public class CourseLessonRegistry {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "lesson_id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String lessonId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String courseId;

    @Column(name = "required_for_completion", nullable = false)
    private boolean requiredForCompletion = true;

    @Column(name = "published", nullable = false)
    private boolean published;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public String getLessonId() { return lessonId; }
    public void setLessonId(String lessonId) { this.lessonId = lessonId; }
    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    public boolean isRequiredForCompletion() { return requiredForCompletion; }
    public void setRequiredForCompletion(boolean requiredForCompletion) { this.requiredForCompletion = requiredForCompletion; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
