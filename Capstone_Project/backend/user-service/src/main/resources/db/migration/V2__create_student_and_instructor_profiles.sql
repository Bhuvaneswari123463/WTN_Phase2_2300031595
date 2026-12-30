ALTER TABLE user_profiles
    ADD COLUMN phone_number VARCHAR(30) NULL AFTER full_name;

CREATE TABLE student_profiles (
    user_id CHAR(36) NOT NULL,
    education VARCHAR(255) NULL,
    interests VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_student_profiles PRIMARY KEY (user_id),
    CONSTRAINT fk_student_profiles_user FOREIGN KEY (user_id)
        REFERENCES user_profiles (user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE instructor_profiles (
    user_id CHAR(36) NOT NULL,
    expertise VARCHAR(255) NULL,
    qualification VARCHAR(255) NULL,
    years_of_experience INT NULL,
    approval_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    review_note VARCHAR(500) NULL,
    reviewed_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_instructor_profiles PRIMARY KEY (user_id),
    CONSTRAINT fk_instructor_profiles_user FOREIGN KEY (user_id)
        REFERENCES user_profiles (user_id) ON DELETE CASCADE,
    CONSTRAINT chk_instructor_approval_status CHECK (approval_status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_instructor_experience CHECK (years_of_experience IS NULL OR (years_of_experience >= 0 AND years_of_experience <= 70))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_instructor_approval ON instructor_profiles (approval_status);

INSERT IGNORE INTO student_profiles (user_id, created_at, updated_at)
SELECT user_id, created_at, updated_at FROM user_profiles WHERE role = 'STUDENT';

INSERT IGNORE INTO instructor_profiles (user_id, expertise, approval_status, created_at, updated_at)
SELECT user_id, expertise, IF(instructor_approved = TRUE, 'APPROVED', 'PENDING'), created_at, updated_at
FROM user_profiles WHERE role = 'INSTRUCTOR';
