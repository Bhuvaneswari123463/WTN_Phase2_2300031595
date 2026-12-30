package com.learnsphere.assessment.entity;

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
@Table(name = "quizzes")
public class Quiz {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, columnDefinition = "CHAR(36)")
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String courseId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "section_id", length = 36, columnDefinition = "CHAR(36)")
    private String sectionId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "instructor_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String instructorId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "instructions", columnDefinition = "TEXT")
    private String instructions;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes = 20;

    @Column(name = "passing_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal passingPercentage = new BigDecimal("70.00");

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts = 3;

    @Column(name = "required_for_completion", nullable = false)
    private boolean requiredForCompletion = true;

    @Column(name = "randomize_questions", nullable = false)
    private boolean randomizeQuestions;

    @Column(name = "randomize_options", nullable = false)
    private boolean randomizeOptions;

    @Enumerated(EnumType.STRING)
    @Column(name = "review_policy", nullable = false, length = 32)
    private AssessmentEnums.ReviewPolicy reviewPolicy = AssessmentEnums.ReviewPolicy.AFTER_SUBMISSION;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private AssessmentEnums.AssessmentStatus status = AssessmentEnums.AssessmentStatus.DRAFT;

    @Column(name = "current_version_number", nullable = false)
    private int currentVersionNumber;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    public String getSectionId() { return sectionId; }
    public void setSectionId(String sectionId) { this.sectionId = sectionId; }
    public String getInstructorId() { return instructorId; }
    public void setInstructorId(String instructorId) { this.instructorId = instructorId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public BigDecimal getPassingPercentage() { return passingPercentage; }
    public void setPassingPercentage(BigDecimal passingPercentage) { this.passingPercentage = passingPercentage; }
    public int getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
    public boolean isRequiredForCompletion() { return requiredForCompletion; }
    public void setRequiredForCompletion(boolean requiredForCompletion) { this.requiredForCompletion = requiredForCompletion; }
    public boolean isRandomizeQuestions() { return randomizeQuestions; }
    public void setRandomizeQuestions(boolean randomizeQuestions) { this.randomizeQuestions = randomizeQuestions; }
    public boolean isRandomizeOptions() { return randomizeOptions; }
    public void setRandomizeOptions(boolean randomizeOptions) { this.randomizeOptions = randomizeOptions; }
    public AssessmentEnums.ReviewPolicy getReviewPolicy() { return reviewPolicy; }
    public void setReviewPolicy(AssessmentEnums.ReviewPolicy reviewPolicy) { this.reviewPolicy = reviewPolicy; }
    public AssessmentEnums.AssessmentStatus getStatus() { return status; }
    public void setStatus(AssessmentEnums.AssessmentStatus status) { this.status = status; }
    public int getCurrentVersionNumber() { return currentVersionNumber; }
    public void setCurrentVersionNumber(int currentVersionNumber) { this.currentVersionNumber = currentVersionNumber; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public long getVersion() { return version; }
    public void setVersion(long version) { this.version = version; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
