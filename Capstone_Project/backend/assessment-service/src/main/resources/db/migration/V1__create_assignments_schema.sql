-- Phase 6A: Assignments, Attachments, Submissions, Grades, History & Outbox

CREATE TABLE assessment_files (
    id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    owner_id CHAR(36) NOT NULL,
    file_scope VARCHAR(32) NOT NULL,
    bucket_name VARCHAR(64) NOT NULL,
    object_key VARCHAR(500) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    checksum_sha256 CHAR(64) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_assessment_files PRIMARY KEY (id),
    CONSTRAINT uk_assessment_files_object_key UNIQUE (object_key),
    CONSTRAINT chk_assessment_files_scope CHECK (file_scope IN ('ASSIGNMENT_ATTACHMENT', 'SUBMISSION_ATTACHMENT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_assessment_files_course ON assessment_files (course_id, owner_id);

CREATE TABLE assignments (
    id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    section_id CHAR(36) NULL,
    instructor_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(1000) NULL,
    instructions TEXT NOT NULL,
    max_marks DECIMAL(7,2) NOT NULL,
    passing_marks DECIMAL(7,2) NOT NULL,
    due_at DATETIME(6) NULL,
    late_submission_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    required_for_completion BOOLEAN NOT NULL DEFAULT TRUE,
    allowed_formats VARCHAR(255) NOT NULL DEFAULT 'PDF,DOCX,TXT,JAVA,ZIP,PNG,JPEG',
    max_attempts INT NOT NULL DEFAULT 3,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    version_number INT NOT NULL DEFAULT 1,
    published_at DATETIME(6) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_assignments PRIMARY KEY (id),
    CONSTRAINT chk_assignments_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT chk_assignments_marks CHECK (max_marks > 0 AND passing_marks >= 0 AND passing_marks <= max_marks),
    CONSTRAINT chk_assignments_attempts CHECK (max_attempts >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_assignments_course_status ON assignments (course_id, status);
CREATE INDEX idx_assignments_instructor ON assignments (instructor_id);

CREATE TABLE assignment_attachments (
    id CHAR(36) NOT NULL,
    assignment_id CHAR(36) NOT NULL,
    file_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_assignment_attachments PRIMARY KEY (id),
    CONSTRAINT fk_assign_att_assignment FOREIGN KEY (assignment_id) REFERENCES assignments (id) ON DELETE CASCADE,
    CONSTRAINT fk_assign_att_file FOREIGN KEY (file_id) REFERENCES assessment_files (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_assign_att_assignment ON assignment_attachments (assignment_id);

CREATE TABLE assignment_submissions (
    id CHAR(36) NOT NULL,
    assignment_id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    student_name VARCHAR(150) NOT NULL,
    attempt_number INT NOT NULL,
    text_answer TEXT NULL,
    status VARCHAR(32) NOT NULL,
    is_late BOOLEAN NOT NULL DEFAULT FALSE,
    marks DECIMAL(7,2) NULL,
    percentage DECIMAL(5,2) NULL,
    passed BOOLEAN NULL,
    feedback TEXT NULL,
    graded_by CHAR(36) NULL,
    graded_at DATETIME(6) NULL,
    submitted_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_assignment_submissions PRIMARY KEY (id),
    CONSTRAINT fk_sub_assignment FOREIGN KEY (assignment_id) REFERENCES assignments (id) ON DELETE CASCADE,
    CONSTRAINT uk_sub_assignment_student_attempt UNIQUE (assignment_id, student_id, attempt_number),
    CONSTRAINT chk_sub_status CHECK (status IN ('SUBMITTED', 'LATE_SUBMITTED', 'GRADED', 'RETURNED_FOR_REVISION'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_sub_assignment_status ON assignment_submissions (assignment_id, status);
CREATE INDEX idx_sub_course_student ON assignment_submissions (course_id, student_id);

CREATE TABLE submission_attachments (
    id CHAR(36) NOT NULL,
    submission_id CHAR(36) NOT NULL,
    file_id CHAR(36) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_submission_attachments PRIMARY KEY (id),
    CONSTRAINT fk_sub_att_submission FOREIGN KEY (submission_id) REFERENCES assignment_submissions (id) ON DELETE CASCADE,
    CONSTRAINT fk_sub_att_file FOREIGN KEY (file_id) REFERENCES assessment_files (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_sub_att_submission ON submission_attachments (submission_id);

CREATE TABLE submission_grades (
    id CHAR(36) NOT NULL,
    submission_id CHAR(36) NOT NULL,
    marks DECIMAL(7,2) NOT NULL,
    max_marks DECIMAL(7,2) NOT NULL,
    percentage DECIMAL(5,2) NOT NULL,
    passed BOOLEAN NOT NULL,
    feedback TEXT NULL,
    graded_by CHAR(36) NOT NULL,
    graded_by_role VARCHAR(32) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_submission_grades PRIMARY KEY (id),
    CONSTRAINT fk_grade_submission FOREIGN KEY (submission_id) REFERENCES assignment_submissions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_grade_submission ON submission_grades (submission_id, created_at DESC);

CREATE TABLE submission_history (
    id CHAR(36) NOT NULL,
    submission_id CHAR(36) NOT NULL,
    from_status VARCHAR(32) NULL,
    to_status VARCHAR(32) NOT NULL,
    actor_id CHAR(36) NOT NULL,
    actor_role VARCHAR(32) NOT NULL,
    note VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_submission_history PRIMARY KEY (id),
    CONSTRAINT fk_sub_hist_submission FOREIGN KEY (submission_id) REFERENCES assignment_submissions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_sub_hist_submission ON submission_history (submission_id, created_at DESC);

CREATE TABLE assessment_sync_queue (
    id CHAR(36) NOT NULL,
    sync_type VARCHAR(48) NOT NULL,
    dedup_key VARCHAR(200) NOT NULL,
    course_id CHAR(36) NOT NULL,
    student_id CHAR(36) NULL,
    payload_json MEDIUMTEXT NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    last_error VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_assessment_sync_queue PRIMARY KEY (id),
    CONSTRAINT uk_assessment_sync_dedup UNIQUE (dedup_key),
    CONSTRAINT chk_sync_type CHECK (sync_type IN ('COURSE_REQUIREMENTS', 'STUDENT_STATUS'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_assessment_sync_course ON assessment_sync_queue (course_id, updated_at);
