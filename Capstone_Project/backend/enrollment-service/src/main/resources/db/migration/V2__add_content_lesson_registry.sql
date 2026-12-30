CREATE TABLE course_lesson_registry (
    lesson_id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    required_for_completion BOOLEAN NOT NULL DEFAULT TRUE,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_course_lesson_registry PRIMARY KEY (lesson_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_lesson_registry_course_pub ON course_lesson_registry (course_id, published, required_for_completion);
