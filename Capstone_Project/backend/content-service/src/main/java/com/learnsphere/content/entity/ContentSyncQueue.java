package com.learnsphere.content.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "content_sync_queue")
@IdClass(ContentSyncQueue.SyncKey.class)
public class ContentSyncQueue {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String courseId;

    @Id
    @Column(name = "sync_type", length = 40, nullable = false)
    private String syncType;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    public String getSyncType() { return syncType; }
    public void setSyncType(String syncType) { this.syncType = syncType; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public static class SyncKey implements Serializable {
        private String courseId;
        private String syncType;

        public SyncKey() {}
        public SyncKey(String courseId, String syncType) {
            this.courseId = courseId;
            this.syncType = syncType;
        }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof SyncKey k)) return false;
            return Objects.equals(courseId, k.courseId) && Objects.equals(syncType, k.syncType);
        }
        @Override public int hashCode() { return Objects.hash(courseId, syncType); }
    }
}
