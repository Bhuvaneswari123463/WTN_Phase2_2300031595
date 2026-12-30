-- Phase 6C: Final Progress Tracking, Assessment Requirement Registry & Course Completion

ALTER TABLE enrollments
    ADD COLUMN lesson_progress_percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00 AFTER progress_percentage,
    ADD COLUMN completed_assignments_count INT NOT NULL DEFAULT 0 AFTER total_lessons_snapshot,
    ADD COLUMN total_assignments_snapshot INT NOT NULL DEFAULT 0 AFTER completed_assignments_count,
    ADD COLUMN completed_quizzes_count INT NOT NULL DEFAULT 0 AFTER total_assignments_snapshot,
    ADD COLUMN total_quizzes_snapshot INT NOT NULL DEFAULT 0 AFTER completed_quizzes_count,
    ADD COLUMN curriculum_version INT NOT NULL DEFAULT 1 AFTER total_quizzes_snapshot,
    ADD COLUMN assessments_synced BOOLEAN NOT NULL DEFAULT FALSE AFTER curriculum_version;

UPDATE enrollments SET lesson_progress_percentage = progress_percentage;

CREATE TABLE course_assessment_registry (
    assessment_id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    assessment_type VARCHAR(16) NOT NULL,
    title VARCHAR(200) NOT NULL,
    required_for_completion BOOLEAN NOT NULL DEFAULT TRUE,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    version_number INT NOT NULL DEFAULT 1,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_course_assessment_registry PRIMARY KEY (assessment_id),
    CONSTRAINT chk_car_type CHECK (assessment_type IN ('ASSIGNMENT', 'QUIZ'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_car_course_pub ON course_assessment_registry (course_id, published, required_for_completion);

CREATE TABLE course_assessment_sync_state (
    course_id CHAR(36) NOT NULL,
    curriculum_version INT NOT NULL DEFAULT 1,
    synced_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_course_assessment_sync_state PRIMARY KEY (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE student_assessment_completions (
    id CHAR(36) NOT NULL,
    enrollment_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    assessment_id CHAR(36) NOT NULL,
    assessment_type VARCHAR(16) NOT NULL,
    status VARCHAR(32) NOT NULL,
    passed BOOLEAN NOT NULL DEFAULT FALSE,
    score_percentage DECIMAL(5,2) NULL,
    best_score_percentage DECIMAL(5,2) NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    source_version BIGINT NOT NULL DEFAULT 0,
    passed_at DATETIME(6) NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_student_assessment_completions PRIMARY KEY (id),
    CONSTRAINT fk_sac_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollments (id) ON DELETE CASCADE,
    CONSTRAINT uk_sac_enrollment_assessment UNIQUE (enrollment_id, assessment_id),
    CONSTRAINT chk_sac_type CHECK (assessment_type IN ('ASSIGNMENT', 'QUIZ'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_sac_course_student ON student_assessment_completions (course_id, student_id, passed);

CREATE TABLE course_completion_history (
    id CHAR(36) NOT NULL,
    enrollment_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    event_type VARCHAR(48) NOT NULL,
    snapshot_json TEXT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_course_completion_history PRIMARY KEY (id),
    CONSTRAINT fk_cch_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollments (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_cch_enrollment ON course_completion_history (enrollment_id, created_at DESC);
