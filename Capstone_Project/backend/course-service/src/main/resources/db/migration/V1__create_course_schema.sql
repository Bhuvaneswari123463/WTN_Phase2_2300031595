CREATE TABLE categories (
    id CHAR(36) NOT NULL,
    name VARCHAR(100) NOT NULL,
    slug VARCHAR(120) NOT NULL,
    description VARCHAR(400) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_categories PRIMARY KEY (id),
    CONSTRAINT uk_categories_name UNIQUE (name),
    CONSTRAINT uk_categories_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE courses (
    id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    slug VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    instructor_id CHAR(36) NOT NULL,
    instructor_name VARCHAR(150) NOT NULL,
    category_id CHAR(36) NOT NULL,
    difficulty VARCHAR(32) NOT NULL,
    language VARCHAR(64) NOT NULL,
    thumbnail_url VARCHAR(500) NULL,
    estimated_duration_minutes INT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL,
    moderation_note VARCHAR(500) NULL,
    average_rating DECIMAL(3,2) NOT NULL DEFAULT 0.00,
    rating_count INT NOT NULL DEFAULT 0,
    published_at DATETIME(6) NULL,
    archived_at DATETIME(6) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_courses PRIMARY KEY (id),
    CONSTRAINT uk_courses_slug UNIQUE (slug),
    CONSTRAINT fk_courses_category FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT chk_courses_difficulty CHECK (difficulty IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    CONSTRAINT chk_courses_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT chk_courses_duration CHECK (estimated_duration_minutes >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_courses_status_published ON courses (status, published_at);
CREATE INDEX idx_courses_category_status ON courses (category_id, status);
CREATE INDEX idx_courses_instructor ON courses (instructor_id);
CREATE INDEX idx_courses_difficulty ON courses (difficulty);

CREATE TABLE course_sections (
    id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1000) NULL,
    position INT NOT NULL,
    estimated_duration_minutes INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_course_sections PRIMARY KEY (id),
    CONSTRAINT fk_course_sections_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE,
    CONSTRAINT uk_course_sections_order UNIQUE (course_id, position),
    CONSTRAINT chk_course_sections_duration CHECK (estimated_duration_minutes >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE course_learning_outcomes (
    id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    outcome_text VARCHAR(300) NOT NULL,
    position INT NOT NULL,
    CONSTRAINT pk_course_outcomes PRIMARY KEY (id),
    CONSTRAINT fk_course_outcomes_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_outcomes_course ON course_learning_outcomes (course_id, position);

CREATE TABLE course_prerequisites (
    id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    prerequisite_text VARCHAR(300) NOT NULL,
    position INT NOT NULL,
    CONSTRAINT pk_course_prerequisites PRIMARY KEY (id),
    CONSTRAINT fk_course_prerequisites_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_prerequisites_course ON course_prerequisites (course_id, position);

CREATE TABLE course_publication_history (
    id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    from_status VARCHAR(32) NULL,
    to_status VARCHAR(32) NOT NULL,
    actor_id CHAR(36) NOT NULL,
    actor_role VARCHAR(32) NOT NULL,
    note VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_course_pub_history PRIMARY KEY (id),
    CONSTRAINT fk_course_pub_history_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_pub_history_course ON course_publication_history (course_id, created_at DESC);

-- Immutable default reference categories only (zero mock courses/users).
INSERT INTO categories (id, name, slug, description, active, created_at, updated_at) VALUES
    ('00000000-0000-0000-0000-000000000101', 'Software Engineering', 'software-engineering', 'Programming languages, architectures, and backend/frontend development', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
    ('00000000-0000-0000-0000-000000000102', 'Data Science & AI', 'data-science-ai', 'Analytics, machine learning, and artificial intelligence', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
    ('00000000-0000-0000-0000-000000000103', 'Cloud & DevOps', 'cloud-devops', 'Containers, CI/CD, observability, and cloud infrastructure', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
    ('00000000-0000-0000-0000-000000000104', 'Cybersecurity', 'cybersecurity', 'Application security, identity management, and network defense', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
    ('00000000-0000-0000-0000-000000000105', 'Product & Design', 'product-design', 'UI/UX design, product strategy, and user research', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
    ('00000000-0000-0000-0000-000000000106', 'Business & Management', 'business-management', 'Leadership, agile delivery, and technical management', TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));
