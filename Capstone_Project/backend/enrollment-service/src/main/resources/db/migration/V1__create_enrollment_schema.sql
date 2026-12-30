CREATE TABLE enrollments (
    id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    student_name VARCHAR(150) NOT NULL,
    course_id CHAR(36) NOT NULL,
    course_title_snapshot VARCHAR(180) NOT NULL,
    course_slug_snapshot VARCHAR(200) NULL,
    course_thumbnail_snapshot VARCHAR(500) NULL,
    instructor_id CHAR(36) NOT NULL,
    instructor_name_snapshot VARCHAR(150) NOT NULL,
    status VARCHAR(32) NOT NULL,
    completed_lessons_count INT NOT NULL DEFAULT 0,
    total_lessons_snapshot INT NOT NULL DEFAULT 0,
    progress_percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    last_accessed_lesson_id CHAR(36) NULL,
    last_accessed_at DATETIME(6) NULL,
    enrolled_at DATETIME(6) NOT NULL,
    cancelled_at DATETIME(6) NULL,
    completed_at DATETIME(6) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_enrollments PRIMARY KEY (id),
    CONSTRAINT uk_enrollments_student_course UNIQUE (student_id, course_id),
    CONSTRAINT chk_enrollments_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT chk_enrollments_progress CHECK (progress_percentage >= 0.00 AND progress_percentage <= 100.00),
    CONSTRAINT chk_enrollments_lessons CHECK (completed_lessons_count >= 0 AND total_lessons_snapshot >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_enrollments_student_status ON enrollments (student_id, status);
CREATE INDEX idx_enrollments_course_status ON enrollments (course_id, status);
CREATE INDEX idx_enrollments_instructor_status ON enrollments (instructor_id, status);

CREATE TABLE enrollment_status_history (
    id CHAR(36) NOT NULL,
    enrollment_id CHAR(36) NOT NULL,
    from_status VARCHAR(32) NULL,
    to_status VARCHAR(32) NOT NULL,
    actor_id CHAR(36) NOT NULL,
    actor_role VARCHAR(32) NOT NULL,
    note VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_enrollment_status_history PRIMARY KEY (id),
    CONSTRAINT fk_enrollment_history_enrollment FOREIGN KEY (enrollment_id)
        REFERENCES enrollments (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_enrollment_history_enrollment ON enrollment_status_history (enrollment_id, created_at DESC);

CREATE TABLE lesson_progress (
    id CHAR(36) NOT NULL,
    enrollment_id CHAR(36) NOT NULL,
    lesson_id CHAR(36) NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    completed_at DATETIME(6) NULL,
    last_accessed_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_lesson_progress PRIMARY KEY (id),
    CONSTRAINT fk_lesson_progress_enrollment FOREIGN KEY (enrollment_id)
        REFERENCES enrollments (id) ON DELETE CASCADE,
    CONSTRAINT uk_lesson_progress_enrollment_lesson UNIQUE (enrollment_id, lesson_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_lesson_progress_enrollment ON lesson_progress (enrollment_id, completed);

CREATE TABLE course_reviews (
    id CHAR(36) NOT NULL,
    enrollment_id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    student_name VARCHAR(150) NOT NULL,
    rating TINYINT NOT NULL,
    comment TEXT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_course_reviews PRIMARY KEY (id),
    CONSTRAINT fk_course_reviews_enrollment FOREIGN KEY (enrollment_id)
        REFERENCES enrollments (id) ON DELETE CASCADE,
    CONSTRAINT uk_reviews_enrollment UNIQUE (enrollment_id),
    CONSTRAINT uk_reviews_course_student UNIQUE (course_id, student_id),
    CONSTRAINT chk_reviews_rating CHECK (rating >= 1 AND rating <= 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_reviews_course_active_created ON course_reviews (course_id, active, created_at DESC);

CREATE TABLE review_replies (
    id CHAR(36) NOT NULL,
    review_id CHAR(36) NOT NULL,
    instructor_id CHAR(36) NOT NULL,
    instructor_name VARCHAR(150) NOT NULL,
    reply_text TEXT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_review_replies PRIMARY KEY (id),
    CONSTRAINT fk_review_replies_review FOREIGN KEY (review_id)
        REFERENCES course_reviews (id) ON DELETE CASCADE,
    CONSTRAINT uk_review_replies_review UNIQUE (review_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE course_completion_records (
    id CHAR(36) NOT NULL,
    enrollment_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    completed_lessons_count INT NOT NULL,
    total_lessons_count INT NOT NULL,
    completion_source VARCHAR(64) NOT NULL,
    completed_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_course_completion_records PRIMARY KEY (id),
    CONSTRAINT fk_completion_enrollment FOREIGN KEY (enrollment_id)
        REFERENCES enrollments (id) ON DELETE CASCADE,
    CONSTRAINT uk_completion_enrollment UNIQUE (enrollment_id),
    CONSTRAINT uk_completion_student_course UNIQUE (student_id, course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE rating_sync_queue (
    course_id CHAR(36) NOT NULL,
    average_rating DECIMAL(3,2) NOT NULL,
    rating_count INT NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    last_error VARCHAR(500) NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_rating_sync_queue PRIMARY KEY (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
