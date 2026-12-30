-- Phase 6B: Online Quizzes, Immutable Published Versions, Questions, Options, Attempts & Answers

CREATE TABLE quizzes (
    id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    section_id CHAR(36) NULL,
    instructor_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(1000) NULL,
    instructions TEXT NULL,
    duration_minutes INT NOT NULL DEFAULT 20,
    passing_percentage DECIMAL(5,2) NOT NULL DEFAULT 70.00,
    max_attempts INT NOT NULL DEFAULT 3,
    required_for_completion BOOLEAN NOT NULL DEFAULT TRUE,
    randomize_questions BOOLEAN NOT NULL DEFAULT FALSE,
    randomize_options BOOLEAN NOT NULL DEFAULT FALSE,
    review_policy VARCHAR(32) NOT NULL DEFAULT 'AFTER_SUBMISSION',
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    current_version_number INT NOT NULL DEFAULT 0,
    published_at DATETIME(6) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_quizzes PRIMARY KEY (id),
    CONSTRAINT chk_quizzes_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT chk_quizzes_review_policy CHECK (review_policy IN ('AFTER_SUBMISSION', 'AFTER_PASS', 'NONE')),
    CONSTRAINT chk_quizzes_duration CHECK (duration_minutes >= 1 AND duration_minutes <= 300),
    CONSTRAINT chk_quizzes_pass CHECK (passing_percentage >= 0 AND passing_percentage <= 100),
    CONSTRAINT chk_quizzes_attempts CHECK (max_attempts >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_quizzes_course_status ON quizzes (course_id, status);
CREATE INDEX idx_quizzes_instructor ON quizzes (instructor_id);

CREATE TABLE quiz_versions (
    id CHAR(36) NOT NULL,
    quiz_id CHAR(36) NOT NULL,
    version_number INT NOT NULL,
    duration_minutes INT NOT NULL,
    passing_percentage DECIMAL(5,2) NOT NULL,
    total_marks DECIMAL(7,2) NOT NULL,
    question_count INT NOT NULL,
    snapshot_json MEDIUMTEXT NOT NULL,
    published_by CHAR(36) NOT NULL,
    published_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_quiz_versions PRIMARY KEY (id),
    CONSTRAINT fk_quiz_versions_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE,
    CONSTRAINT uk_quiz_versions_num UNIQUE (quiz_id, version_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE quiz_questions (
    id CHAR(36) NOT NULL,
    quiz_id CHAR(36) NOT NULL,
    question_text TEXT NOT NULL,
    question_type VARCHAR(32) NOT NULL,
    marks DECIMAL(7,2) NOT NULL,
    explanation TEXT NULL,
    position INT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_quiz_questions PRIMARY KEY (id),
    CONSTRAINT fk_quiz_q_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE,
    CONSTRAINT chk_quiz_q_type CHECK (question_type IN ('SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'TRUE_FALSE')),
    CONSTRAINT chk_quiz_q_marks CHECK (marks > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_quiz_q_quiz_pos ON quiz_questions (quiz_id, position);

CREATE TABLE question_options (
    id CHAR(36) NOT NULL,
    question_id CHAR(36) NOT NULL,
    option_text VARCHAR(1000) NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    position INT NOT NULL,
    CONSTRAINT pk_question_options PRIMARY KEY (id),
    CONSTRAINT fk_q_opt_question FOREIGN KEY (question_id) REFERENCES quiz_questions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_q_opt_question_pos ON question_options (question_id, position);

CREATE TABLE quiz_attempts (
    id CHAR(36) NOT NULL,
    quiz_id CHAR(36) NOT NULL,
    quiz_version_id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    student_name VARCHAR(150) NOT NULL,
    attempt_number INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    question_order_json TEXT NOT NULL,
    option_orders_json TEXT NOT NULL,
    obtained_marks DECIMAL(7,2) NULL,
    total_marks DECIMAL(7,2) NOT NULL,
    percentage DECIMAL(5,2) NULL,
    passed BOOLEAN NULL,
    auto_submitted BOOLEAN NOT NULL DEFAULT FALSE,
    started_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    submitted_at DATETIME(6) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_quiz_attempts PRIMARY KEY (id),
    CONSTRAINT fk_attempt_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE,
    CONSTRAINT fk_attempt_version FOREIGN KEY (quiz_version_id) REFERENCES quiz_versions (id) ON DELETE RESTRICT,
    CONSTRAINT uk_attempt_quiz_student_num UNIQUE (quiz_id, student_id, attempt_number),
    CONSTRAINT chk_attempt_status CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'EXPIRED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_attempt_quiz_student_status ON quiz_attempts (quiz_id, student_id, status);
CREATE INDEX idx_attempt_course_student ON quiz_attempts (course_id, student_id);

CREATE TABLE quiz_attempt_answers (
    id CHAR(36) NOT NULL,
    attempt_id CHAR(36) NOT NULL,
    question_id CHAR(36) NOT NULL,
    selected_option_ids_json TEXT NULL,
    flagged_for_review BOOLEAN NOT NULL DEFAULT FALSE,
    is_correct BOOLEAN NULL,
    awarded_marks DECIMAL(7,2) NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_quiz_attempt_answers PRIMARY KEY (id),
    CONSTRAINT fk_ans_attempt FOREIGN KEY (attempt_id) REFERENCES quiz_attempts (id) ON DELETE CASCADE,
    CONSTRAINT uk_ans_attempt_question UNIQUE (attempt_id, question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
