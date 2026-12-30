CREATE TABLE lessons (
    id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    section_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1000) NULL,
    lesson_type VARCHAR(32) NOT NULL,
    text_content LONGTEXT NULL,
    video_duration_seconds INT NOT NULL DEFAULT 0,
    position INT NOT NULL,
    required_for_completion BOOLEAN NOT NULL DEFAULT TRUE,
    preview_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    published_at DATETIME(6) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_lessons PRIMARY KEY (id),
    CONSTRAINT uk_lessons_section_position UNIQUE (section_id, position),
    CONSTRAINT chk_lessons_type CHECK (lesson_type IN ('TEXT', 'VIDEO', 'DOCUMENT')),
    CONSTRAINT chk_lessons_duration CHECK (video_duration_seconds >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_lessons_course_published ON lessons (course_id, published);
CREATE INDEX idx_lessons_section_pos ON lessons (section_id, position);

CREATE TABLE lesson_materials (
    id CHAR(36) NOT NULL,
    lesson_id CHAR(36) NOT NULL,
    asset_id CHAR(36) NOT NULL,
    course_id CHAR(36) NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    downloadable BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_lesson_materials PRIMARY KEY (id),
    CONSTRAINT fk_lesson_materials_lesson FOREIGN KEY (lesson_id)
        REFERENCES lessons (id) ON DELETE CASCADE,
    CONSTRAINT fk_lesson_materials_asset FOREIGN KEY (asset_id)
        REFERENCES material_assets (id) ON DELETE CASCADE,
    CONSTRAINT uk_lesson_materials_asset UNIQUE (asset_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_lesson_materials_lesson ON lesson_materials (lesson_id, display_order);
CREATE INDEX idx_lesson_materials_course ON lesson_materials (course_id);

CREATE TABLE lesson_publication_history (
    id CHAR(36) NOT NULL,
    lesson_id CHAR(36) NOT NULL,
    from_published BOOLEAN NULL,
    to_published BOOLEAN NOT NULL,
    actor_id CHAR(36) NOT NULL,
    actor_role VARCHAR(32) NOT NULL,
    note VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_lesson_pub_history PRIMARY KEY (id),
    CONSTRAINT fk_lesson_pub_history_lesson FOREIGN KEY (lesson_id)
        REFERENCES lessons (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_lesson_pub_history_lesson ON lesson_publication_history (lesson_id, created_at DESC);

CREATE TABLE content_sync_queue (
    course_id CHAR(36) NOT NULL,
    sync_type VARCHAR(40) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    last_error VARCHAR(500) NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_content_sync_queue PRIMARY KEY (course_id, sync_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
