package com.learnsphere.certificate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "certificates")
public class Certificate {

    public enum Status { ISSUED, REVOKED }

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, columnDefinition = "CHAR(36)")
    private String id;

    @Column(name = "certificate_number", nullable = false, unique = true, length = 32)
    private String certificateNumber;

    @Column(name = "verification_code", nullable = false, unique = true, length = 32)
    private String verificationCode;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "student_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String studentId;

    @Column(name = "student_name", nullable = false, length = 150)
    private String studentName;

    @Column(name = "student_email", length = 255)
    private String studentEmail;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String courseId;

    @Column(name = "course_title", nullable = false, length = 200)
    private String courseTitle;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "instructor_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String instructorId;

    @Column(name = "instructor_name", nullable = false, length = 150)
    private String instructorName;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "enrollment_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String enrollmentId;

    @Column(name = "completion_date", nullable = false)
    private LocalDate completionDate;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private Status status = Status.ISSUED;

    @Column(name = "revoked_reason", length = 500)
    private String revokedReason;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "revoked_by", length = 36, columnDefinition = "CHAR(36)")
    private String revokedBy;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "storage_bucket", nullable = false, length = 64)
    private String storageBucket;

    @Column(name = "storage_key", nullable = false, unique = true, length = 500)
    private String storageKey;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "pdf_checksum_sha256", nullable = false, length = 64, columnDefinition = "CHAR(64)")
    private String pdfChecksumSha256;

    @Column(name = "pdf_size_bytes", nullable = false)
    private long pdfSizeBytes;

    @Column(name = "notification_sent", nullable = false)
    private boolean notificationSent;

    @Column(name = "notification_sent_at")
    private Instant notificationSentAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCertificateNumber() { return certificateNumber; }
    public void setCertificateNumber(String certificateNumber) { this.certificateNumber = certificateNumber; }
    public String getVerificationCode() { return verificationCode; }
    public void setVerificationCode(String verificationCode) { this.verificationCode = verificationCode; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getStudentEmail() { return studentEmail; }
    public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    public String getCourseTitle() { return courseTitle; }
    public void setCourseTitle(String courseTitle) { this.courseTitle = courseTitle; }
    public String getInstructorId() { return instructorId; }
    public void setInstructorId(String instructorId) { this.instructorId = instructorId; }
    public String getInstructorName() { return instructorName; }
    public void setInstructorName(String instructorName) { this.instructorName = instructorName; }
    public String getEnrollmentId() { return enrollmentId; }
    public void setEnrollmentId(String enrollmentId) { this.enrollmentId = enrollmentId; }
    public LocalDate getCompletionDate() { return completionDate; }
    public void setCompletionDate(LocalDate completionDate) { this.completionDate = completionDate; }
    public Instant getIssuedAt() { return issuedAt; }
    public void setIssuedAt(Instant issuedAt) { this.issuedAt = issuedAt; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getRevokedReason() { return revokedReason; }
    public void setRevokedReason(String revokedReason) { this.revokedReason = revokedReason; }
    public String getRevokedBy() { return revokedBy; }
    public void setRevokedBy(String revokedBy) { this.revokedBy = revokedBy; }
    public Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }
    public String getStorageBucket() { return storageBucket; }
    public void setStorageBucket(String storageBucket) { this.storageBucket = storageBucket; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public String getPdfChecksumSha256() { return pdfChecksumSha256; }
    public void setPdfChecksumSha256(String pdfChecksumSha256) { this.pdfChecksumSha256 = pdfChecksumSha256; }
    public long getPdfSizeBytes() { return pdfSizeBytes; }
    public void setPdfSizeBytes(long pdfSizeBytes) { this.pdfSizeBytes = pdfSizeBytes; }
    public boolean isNotificationSent() { return notificationSent; }
    public void setNotificationSent(boolean notificationSent) { this.notificationSent = notificationSent; }
    public Instant getNotificationSentAt() { return notificationSentAt; }
    public void setNotificationSentAt(Instant notificationSentAt) { this.notificationSentAt = notificationSentAt; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
