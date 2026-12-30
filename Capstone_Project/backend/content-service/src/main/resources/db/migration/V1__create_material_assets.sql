CREATE TABLE material_assets (
    id CHAR(36) NOT NULL,
    course_id CHAR(36) NULL,
    lesson_id CHAR(36) NULL,
    owner_id CHAR(36) NOT NULL,
    asset_scope VARCHAR(32) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(500) NULL,
    original_filename VARCHAR(255) NOT NULL,
    storage_bucket VARCHAR(64) NOT NULL,
    storage_key VARCHAR(500) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    checksum_sha256 CHAR(64) NOT NULL,
    is_preview BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_material_assets PRIMARY KEY (id),
    CONSTRAINT uk_material_assets_storage_key UNIQUE (storage_key),
    CONSTRAINT chk_material_scope CHECK (asset_scope IN ('LESSON_MATERIAL', 'COURSE_THUMBNAIL', 'USER_AVATAR'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_assets_lesson_order ON material_assets (lesson_id, display_order);
CREATE INDEX idx_assets_course_scope ON material_assets (course_id, asset_scope);
CREATE INDEX idx_assets_owner ON material_assets (owner_id);
