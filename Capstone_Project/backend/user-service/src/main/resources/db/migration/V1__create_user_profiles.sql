CREATE TABLE user_profiles (
    user_id CHAR(36) NOT NULL,
    email VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    role VARCHAR(32) NOT NULL,
    account_status VARCHAR(32) NOT NULL,
    instructor_approved BOOLEAN NOT NULL DEFAULT FALSE,
    headline VARCHAR(180) NULL,
    bio TEXT NULL,
    expertise VARCHAR(255) NULL,
    avatar_url VARCHAR(500) NULL,
    website_url VARCHAR(500) NULL,
    linkedin_url VARCHAR(500) NULL,
    timezone VARCHAR(64) NOT NULL DEFAULT 'UTC',
    email_notifications BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_user_profiles PRIMARY KEY (user_id),
    CONSTRAINT uk_user_profiles_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_profiles_role_status ON user_profiles (role, account_status);
CREATE INDEX idx_profiles_full_name ON user_profiles (full_name);
