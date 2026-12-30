package com.learnsphere.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "course_assessment_sync_state")
public class CourseAssessmentSyncState {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", length = 36, columnDefinition = "CHAR(36)")
    private String courseId;

    @Column(name = "curriculum_version", nullable = false)
    private int curriculumVersion = 1;

    @Column(name = "synced_at", nullable = false)
    private Instant syncedAt;

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    public int getCurriculumVersion() { return curriculumVersion; }
    public void setCurriculumVersion(int curriculumVersion) { this.curriculumVersion = curriculumVersion; }
    public Instant getSyncedAt() { return syncedAt; }
    public void setSyncedAt(Instant syncedAt) { this.syncedAt = syncedAt; }
}
