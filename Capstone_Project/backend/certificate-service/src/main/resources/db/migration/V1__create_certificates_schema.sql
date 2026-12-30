-- Phase 7: Certificates & Audit Log

CREATE TABLE certificates (
    id CHAR(36) NOT NULL,
    certificate_number VARCHAR(32) NOT NULL,
    verification_code VARCHAR(32) NOT NULL,
    student_id CHAR(36) NOT NULL,
    student_name VARCHAR(150) NOT NULL,
    student_email VARCHAR(255) NULL,
    course_id CHAR(36) NOT NULL,
    course_title VARCHAR(200) NOT NULL,
    instructor_id CHAR(36) NOT NULL,
    instructor_name VARCHAR(150) NOT NULL,
    enrollment_id CHAR(36) NOT NULL,
    completion_date DATE NOT NULL,
    issued_at DATETIME(6) NOT NULL,
    status VARCHAR(24) NOT NULL,
    revoked_reason VARCHAR(500) NULL,
    revoked_by CHAR(36) NULL,
    revoked_at DATETIME(6) NULL,
    storage_bucket VARCHAR(64) NOT NULL,
    storage_key VARCHAR(500) NOT NULL,
    pdf_checksum_sha256 CHAR(64) NOT NULL,
    pdf_size_bytes BIGINT NOT NULL,
    notification_sent BOOLEAN NOT NULL DEFAULT FALSE,
    notification_sent_at DATETIME(6) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_certificates PRIMARY KEY (id),
    CONSTRAINT uk_certificates_student_course UNIQUE (student_id, course_id),
    CONSTRAINT uk_certificates_number UNIQUE (certificate_number),
    CONSTRAINT uk_certificates_verification_code UNIQUE (verification_code),
    CONSTRAINT uk_certificates_storage_key UNIQUE (storage_key),
    CONSTRAINT chk_certificates_status CHECK (status IN ('ISSUED', 'REVOKED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_certificates_student ON certificates (student_id, issued_at DESC);
CREATE INDEX idx_certificates_course ON certificates (course_id, status);
CREATE INDEX idx_certificates_status ON certificates (status, issued_at DESC);

CREATE TABLE certificate_audit_log (
    id CHAR(36) NOT NULL,
    certificate_id CHAR(36) NOT NULL,
    action VARCHAR(32) NOT NULL,
    actor_id CHAR(36) NULL,
    actor_role VARCHAR(32) NOT NULL,
    note VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_certificate_audit_log PRIMARY KEY (id),
    CONSTRAINT fk_cert_audit_cert FOREIGN KEY (certificate_id) REFERENCES certificates (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_cert_audit_cert ON certificate_audit_log (certificate_id, created_at DESC);
