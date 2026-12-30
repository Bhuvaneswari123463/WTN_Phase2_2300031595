package com.learnsphere.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "course_assessment_registry")
public class CourseAssessmentRegistry {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "assessment_id", length = 36, columnDefinition = "CHAR(36)")
    private String assessmentId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String courseId;

    @Column(name = "assessment_type", nullable = false, length = 16)
    private String assessmentType;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "required_for_completion", nullable = false)
    private boolean requiredForCompletion;

    @Column(name = "published", nullable = false)
    private boolean published;

    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public String getAssessmentId() { return assessmentId; }
    public void setAssessmentId(String assessmentId) { this.assessmentId = assessmentId; }
    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    public String getAssessmentType() { return assessmentType; }
    public void setAssessmentType(String assessmentType) { this.assessmentType = assessmentType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public boolean isRequiredForCompletion() { return requiredForCompletion; }
    public void setRequiredForCompletion(boolean requiredForCompletion) { this.requiredForCompletion = requiredForCompletion; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public int getVersionNumber() { return versionNumber; }
    public void setVersionNumber(int versionNumber) { this.versionNumber = versionNumber; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
