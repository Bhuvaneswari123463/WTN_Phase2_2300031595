# LearnSphere — Database Design

---

## 1. Global Database Standards

- **Engine:** MySQL `8.0`, `InnoDB`, character set `utf8mb4`, collation `utf8mb4_unicode_ci`.
- **Isolation:** Strict **database-per-service**. Each service connects using its own dedicated MySQL user with privileges granted **only** to its own schema. No cross-database foreign keys, views, or joins.
- **Primary Keys:** `CHAR(36)` UUIDs generated in application code (`UUID.randomUUID()`).
- **Timestamps:** `DATETIME(6)` stored in UTC, mapped to `java.time.Instant`.
- **Soft References:** Cross-service references (e.g., `instructor_id`, `course_id`, `student_id`, `lesson_id`) are stored as indexed `CHAR(36)` logical IDs with optional immutable snapshot fields where historical integrity matters (e.g., certificate names/titles).
- **Migrations:** Flyway (`src/main/resources/db/migration/V{n}__{description}.sql`). Hibernate runs with `spring.jpa.hibernate.ddl-auto=validate`.
- **Seed Policy:** Migrations contain **only** DDL and immutable reference lookup data (roles, default categories). Zero mock users, courses, or enrollments.
- **Concurrency & Idempotency:** Optimistic locking `version BIGINT NOT NULL DEFAULT 0` on mutable aggregate roots; `UNIQUE` constraints enforce idempotency on natural keys.

---

## 2. Databases & Isolated Users

| Service | Schema Name | DB User Env Var | DB Password Env Var |
|---|---|---|---|
| `auth-service` | `learnsphere_auth` | `AUTH_DB_USER` | `AUTH_DB_PASSWORD` |
| `user-service` | `learnsphere_users` | `USER_DB_USER` | `USER_DB_PASSWORD` |
| `course-service` | `learnsphere_courses` | `COURSE_DB_USER` | `COURSE_DB_PASSWORD` |
| `enrollment-service` | `learnsphere_enrollments` | `ENROLLMENT_DB_USER` | `ENROLLMENT_DB_PASSWORD` |
| `content-service` | `learnsphere_content` | `CONTENT_DB_USER` | `CONTENT_DB_PASSWORD` |
| `assessment-service` | `learnsphere_assessments` | `ASSESSMENT_DB_USER` | `ASSESSMENT_DB_PASSWORD` |
| `certificate-service` | `learnsphere_certificates` | `CERTIFICATE_DB_USER` | `CERTIFICATE_DB_PASSWORD` |

---

## 3. Schema Definitions

### 3.1 `learnsphere_auth` (AuthService)

```mermaid
erDiagram
    ROLES ||--o{ USER_ACCOUNTS : assigns
    USER_ACCOUNTS ||--o{ REFRESH_TOKENS : owns

    ROLES {
        smallint id PK
        varchar code UK "ADMIN | INSTRUCTOR | STUDENT"
        varchar description
    }
    USER_ACCOUNTS {
        char36 id PK
        varchar email UK
        varchar password_hash "BCrypt(12)"
        smallint role_id FK
        varchar status "ACTIVE | PENDING_APPROVAL | SUSPENDED"
        varchar full_name
        datetime6 last_login_at
        bigint version
        datetime6 created_at
        datetime6 updated_at
    }
    REFRESH_TOKENS {
        char36 id PK
        char36 user_id FK
        char36 family_id
        char64 token_hash UK "SHA-256 hex"
        datetime6 expires_at
        datetime6 revoked_at
        char36 replaced_by_id
        varchar user_agent
        datetime6 created_at
    }
```

**Tables & Indexes:**
- `roles`: `id SMALLINT PK`, `code VARCHAR(32) NOT NULL UNIQUE`, `description VARCHAR(120) NOT NULL`. Seeded in `V1` with `ADMIN`, `INSTRUCTOR`, `STUDENT`.
- `user_accounts`:
  - `id CHAR(36) PK`, `email VARCHAR(255) NOT NULL`, `password_hash VARCHAR(255) NOT NULL`, `role_id SMALLINT NOT NULL FK -> roles(id)`, `status VARCHAR(32) NOT NULL`, `full_name VARCHAR(150) NOT NULL`, `last_login_at DATETIME(6) NULL`, `version BIGINT NOT NULL DEFAULT 0`, `created_at DATETIME(6) NOT NULL`, `updated_at DATETIME(6) NOT NULL`.
  - Unique: `uk_user_accounts_email (email)` (stored lowercased/trimmed).
  - Indexes: `idx_user_accounts_role_status (role_id, status)`.
- `refresh_tokens`:
  - `id CHAR(36) PK`, `user_id CHAR(36) NOT NULL FK -> user_accounts(id) ON DELETE CASCADE`, `family_id CHAR(36) NOT NULL`, `token_hash CHAR(64) NOT NULL`, `expires_at DATETIME(6) NOT NULL`, `revoked_at DATETIME(6) NULL`, `replaced_by_id CHAR(36) NULL`, `user_agent VARCHAR(255) NULL`, `created_at DATETIME(6) NOT NULL`.
  - Unique: `uk_refresh_tokens_hash (token_hash)`.
  - Indexes: `idx_refresh_tokens_user (user_id)`, `idx_refresh_tokens_family (family_id)`, `idx_refresh_tokens_expires (expires_at)`.

---

### 3.2 `learnsphere_users` (UserService)

**`user_profiles`**
- `user_id CHAR(36) PK` *(matches `learnsphere_auth.user_accounts.id`)*
- `email VARCHAR(255) NOT NULL UNIQUE`
- `full_name VARCHAR(150) NOT NULL`
- `role VARCHAR(32) NOT NULL` (`ADMIN` | `INSTRUCTOR` | `STUDENT`)
- `account_status VARCHAR(32) NOT NULL` (`ACTIVE` | `PENDING_APPROVAL` | `SUSPENDED`)
- `headline VARCHAR(180) NULL`
- `bio TEXT NULL`
- `expertise VARCHAR(255) NULL` *(comma-separated tags for instructors)*
- `avatar_url VARCHAR(500) NULL`
- `website_url VARCHAR(500) NULL`
- `linkedin_url VARCHAR(500) NULL`
- `timezone VARCHAR(64) NOT NULL DEFAULT 'UTC'`
- `email_notifications BOOLEAN NOT NULL DEFAULT TRUE`
- `version BIGINT NOT NULL DEFAULT 0`
- `created_at DATETIME(6) NOT NULL`
- `updated_at DATETIME(6) NOT NULL`
- Indexes: `idx_profiles_role_status (role, account_status)`, `idx_profiles_full_name (full_name)`.

---

### 3.3 `learnsphere_courses` (CourseService)

```mermaid
erDiagram
    CATEGORIES ||--o{ COURSES : categorizes
    COURSES ||--o{ COURSE_SECTIONS : contains
    COURSE_SECTIONS ||--o{ LESSONS : contains

    CATEGORIES {
        char36 id PK
        varchar name UK
        varchar slug UK
        varchar description
        boolean active
        datetime6 created_at
    }
    COURSES {
        char36 id PK
        varchar title
        varchar slug UK
        varchar subtitle
        text description
        char36 category_id FK
        char36 instructor_id
        varchar instructor_name
        varchar level "BEGINNER | INTERMEDIATE | ADVANCED"
        varchar language
        varchar status "DRAFT | PENDING_REVIEW | PUBLISHED | REJECTED | ARCHIVED"
        text review_note
        varchar thumbnail_url
        decimal average_rating
        int rating_count
        int lesson_count
        int total_duration_minutes
        text learning_objectives
        text prerequisites
        datetime6 published_at
        bigint version
        datetime6 created_at
        datetime6 updated_at
    }
    COURSE_SECTIONS {
        char36 id PK
        char36 course_id FK
        varchar title
        varchar description
        int position
        datetime6 created_at
        datetime6 updated_at
    }
    LESSONS {
        char36 id PK
        char36 course_id FK
        char36 section_id FK
        varchar title
        text content_markdown
        varchar lesson_type "VIDEO | ARTICLE | RESOURCE | MIXED"
        int duration_minutes
        int position
        boolean preview_enabled
        boolean required_for_completion
        datetime6 created_at
        datetime6 updated_at
    }
```

**Notes & Indexes:**
- `categories`: Seeded in `V1` with immutable taxonomy (`Software Engineering`, `Data Science & AI`, `Cloud & DevOps`, `Cybersecurity`, `Product & Design`, `Business & Management`).
- `courses`:
  - `average_rating DECIMAL(3,2) NOT NULL DEFAULT 0.00`, `rating_count INT NOT NULL DEFAULT 0` (maintained via one-way internal sync from `enrollment-service`).
  - `lesson_count INT NOT NULL DEFAULT 0`, `total_duration_minutes INT NOT NULL DEFAULT 0` (recalculated transactionally on lesson create/update/delete).
  - Indexes: `idx_courses_status_published (status, published_at)`, `idx_courses_category_status (category_id, status)`, `idx_courses_instructor (instructor_id)`, `idx_courses_level (level)`, `idx_courses_rating (average_rating DESC)`.
- `course_sections`:
  - Unique: `uk_section_course_pos (course_id, position)` (reordered carefully inside transactions).
- `lessons`:
  - Stores `course_id` directly for efficient single-index count/list queries.
  - Unique: `uk_lesson_section_pos (section_id, position)`.
  - Indexes: `idx_lessons_course (course_id)`.

---

### 3.4 `learnsphere_enrollments` (EnrollmentService — Implemented Phase 4 `V1`)

Tables provisioned via [V1__create_enrollment_schema.sql](file:///c:/Users/bhuva/OneDrive/Desktop/LMS/learnsphere-lms/backend/enrollment-service/src/main/resources/db/migration/V1__create_enrollment_schema.sql) (all UUIDs `CHAR(36)` mapped with `@JdbcTypeCode(SqlTypes.CHAR)`):

- **`enrollments`**: `id`, `student_id`, `student_name`, `course_id`, `course_title_snapshot`, `course_slug_snapshot`, `course_thumbnail_snapshot`, `instructor_id`, `instructor_name_snapshot`, `status` (`ACTIVE` | `COMPLETED` | `CANCELLED`), `completed_lessons_count`, `total_lessons_snapshot`, `progress_percentage`, `last_accessed_lesson_id`, `last_accessed_at`, `enrolled_at`, `cancelled_at`, `completed_at`, `version`, `updated_at`.
  - `UNIQUE uk_enrollments_student_course (student_id, course_id)`, `CHECK (status IN ('ACTIVE','COMPLETED','CANCELLED'))`, `CHECK (progress_percentage BETWEEN 0 AND 100)`.
- **`enrollment_status_history`**: audit trail of enrollment state transitions (`from_status`, `to_status`, `actor_id`, `actor_role`, `note`, `created_at`).
- **`lesson_progress`**: `UNIQUE uk_lesson_progress_enrollment_lesson (enrollment_id, lesson_id)`, `completed`, `completed_at`, `last_accessed_at`, `updated_at`.
- **`course_reviews`**: `UNIQUE uk_reviews_enrollment (enrollment_id)`, `UNIQUE uk_reviews_course_student (course_id, student_id)`, `rating TINYINT CHECK (rating BETWEEN 1 AND 5)`, `comment TEXT`, `active BOOLEAN`, `version`.
- **`review_replies`**: `UNIQUE uk_review_replies_review (review_id)`, `instructor_id`, `instructor_name`, `reply_text TEXT`, timestamps.
- **`course_completion_records`**: `UNIQUE uk_completion_enrollment (enrollment_id)`, `UNIQUE uk_completion_student_course (student_id, course_id)`, lesson counts, `completion_source`, `completed_at`.
- **`rating_sync_queue`**: outbox table (`course_id PK`, `average_rating`, `rating_count`, `attempts`, `last_error`, `updated_at`) for reliable one-way rating reconciliation to `course-service`.

---

### 3.5 `learnsphere_content` (ContentService)

**`material_assets`**
- `id CHAR(36) PK`
- `course_id CHAR(36) NULL` *(NULL for user avatars)*
- `lesson_id CHAR(36) NULL` *(NULL for course thumbnails & avatars)*
- `owner_id CHAR(36) NOT NULL` *(uploader userId)*
- `asset_scope VARCHAR(32) NOT NULL` (`LESSON_MATERIAL` | `COURSE_THUMBNAIL` | `USER_AVATAR`)
- `title VARCHAR(200) NOT NULL`
- `description VARCHAR(500) NULL`
- `original_filename VARCHAR(255) NOT NULL`
- `storage_bucket VARCHAR(64) NOT NULL`
- `storage_key VARCHAR(500) NOT NULL UNIQUE`
- `content_type VARCHAR(120) NOT NULL`
- `file_size_bytes BIGINT NOT NULL`
- `checksum_sha256 CHAR(64) NOT NULL`
- `is_preview BOOLEAN NOT NULL DEFAULT FALSE`
- `display_order INT NOT NULL DEFAULT 0`
- `created_at DATETIME(6) NOT NULL`
- `updated_at DATETIME(6) NOT NULL`
- Indexes: `idx_assets_lesson_order (lesson_id, display_order)`, `idx_assets_course_scope (course_id, asset_scope)`, `idx_assets_owner (owner_id)`.

---

### 3.6 `learnsphere_assessments` (AssessmentService)

```mermaid
erDiagram
    QUIZZES ||--o{ QUIZ_QUESTIONS : has
    QUIZ_QUESTIONS ||--o{ QUIZ_OPTIONS : has
    QUIZZES ||--o{ QUIZ_ATTEMPTS : records
    QUIZ_ATTEMPTS ||--o{ QUIZ_ATTEMPT_ANSWERS : stores
    ASSIGNMENTS ||--o{ ASSIGNMENT_SUBMISSIONS : receives

    QUIZZES {
        char36 id PK
        char36 course_id
        char36 lesson_id
        varchar title
        text instructions
        int passing_score_percent
        int time_limit_minutes
        int max_attempts
        boolean required_for_certificate
        boolean published
        bigint version
        datetime6 created_at
        datetime6 updated_at
    }
    QUIZ_QUESTIONS {
        char36 id PK
        char36 quiz_id FK
        text prompt
        varchar question_type "SINGLE_CHOICE | MULTI_CHOICE | TRUE_FALSE"
        int points
        int position
        text explanation
    }
    QUIZ_OPTIONS {
        char36 id PK
        char36 question_id FK
        varchar option_text
        boolean is_correct
        int position
    }
    QUIZ_ATTEMPTS {
        char36 id PK
        char36 quiz_id FK
        char36 student_id
        varchar student_name
        int attempt_number
        varchar status "IN_PROGRESS | SUBMITTED | EXPIRED"
        int earned_points
        int total_points
        decimal score_percent
        boolean passed
        datetime6 started_at
        datetime6 expires_at
        datetime6 submitted_at
        bigint version
    }
    QUIZ_ATTEMPT_ANSWERS {
        char36 id PK
        char36 attempt_id FK
        char36 question_id FK
        json selected_option_ids
        boolean is_correct
        int awarded_points
    }
    ASSIGNMENTS {
        char36 id PK
        char36 course_id
        char36 lesson_id
        varchar title
        text instructions
        int max_score
        int passing_score
        datetime6 due_at
        boolean required_for_certificate
        boolean published
        varchar prompt_storage_key
        varchar prompt_filename
        varchar prompt_content_type
        bigint prompt_size_bytes
        bigint version
        datetime6 created_at
        datetime6 updated_at
    }
    ASSIGNMENT_SUBMISSIONS {
        char36 id PK
        char36 assignment_id FK
        char36 student_id
        varchar student_name
        text text_response
        varchar file_storage_key
        varchar file_original_name
        varchar file_content_type
        bigint file_size_bytes
        varchar status "SUBMITTED | GRADED | RETURNED"
        int score
        boolean passed
        text feedback
        char36 graded_by
        datetime6 submitted_at
        datetime6 graded_at
        bigint version
        datetime6 updated_at
    }
```

**Key Constraints & Indexes:**
- `quiz_attempts`: `UNIQUE uk_quiz_student_attempt (quiz_id, student_id, attempt_number)`, index `idx_quiz_attempts_student_quiz (student_id, quiz_id, passed)`.
- `quiz_attempt_answers`: `UNIQUE uk_attempt_question (attempt_id, question_id)`.
- `assignment_submissions`: `UNIQUE uk_assignment_student (assignment_id, student_id)` *(single active submission updated while ungraded/returned)*, index `idx_submissions_assignment_status (assignment_id, status)`.
- `quizzes` / `assignments`: index `(course_id, published)`.

---

### 3.7 `learnsphere_certificates` (CertificateService)

**`certificates`**
- `id CHAR(36) PK`
- `certificate_code VARCHAR(32) NOT NULL UNIQUE` *(e.g. `LS-2026-8F4A2B1C`)*
- `student_id CHAR(36) NOT NULL`
- `student_name_snapshot VARCHAR(150) NOT NULL`
- `course_id CHAR(36) NOT NULL`
- `course_title_snapshot VARCHAR(200) NOT NULL`
- `instructor_id CHAR(36) NOT NULL`
- `instructor_name_snapshot VARCHAR(150) NOT NULL`
- `enrollment_id CHAR(36) NOT NULL`
- `completion_date DATE NOT NULL`
- `average_assessment_score DECIMAL(5,2) NULL`
- `storage_bucket VARCHAR(64) NOT NULL`
- `storage_key VARCHAR(500) NOT NULL UNIQUE`
- `pdf_checksum_sha256 CHAR(64) NOT NULL`
- `pdf_size_bytes BIGINT NOT NULL`
- `revoked BOOLEAN NOT NULL DEFAULT FALSE`
- `revoked_reason VARCHAR(255) NULL`
- `issued_at DATETIME(6) NOT NULL`
- Unique: `uk_certificates_student_course (student_id, course_id)` *(strict issuance idempotency)*.
- Unique: `uk_certificates_code (certificate_code)`.
- Indexes: `idx_certificates_student (student_id)`, `idx_certificates_course (course_id)`.


---

## 4. Phase 5 Forward-Only Flyway V2 Additions

No previously applied `V1` migrations were modified. All UUID columns use `CHAR(36)` mapped with `@JdbcTypeCode(SqlTypes.CHAR)`.

- **`learnsphere_content` (`V2__create_lessons_and_materials.sql`):**
  - `lessons` (`id`, `course_id`, `section_id`, `title`, `description`, `lesson_type`, `text_content`, `video_duration_seconds`, `position`, `required_for_completion`, `preview_enabled`, `published`, `version`, audit timestamps; unique `(section_id, position)`).
  - `lesson_materials` (`id`, `lesson_id` FK, `asset_id` FK → `material_assets`, `title`, `description`, `downloadable`, `display_order`, audit timestamps).
  - `lesson_publication_history` (`id`, `lesson_id` FK, `from_published`, `to_published`, `actor_id`, `actor_role`, `note`, `created_at`).
  - `content_sync_queue` (reliable outbox table for retrying one-way readiness and lesson-registry syncs).
- **`learnsphere_courses` (`V2__add_content_readiness_projection.sql`):**
  - Added `published_lesson_count INT NOT NULL DEFAULT 0` and `content_ready BOOLEAN NOT NULL DEFAULT FALSE` to `courses`.
- **`learnsphere_enrollments` (`V2__add_content_lesson_registry.sql`):**
  - Added `course_lesson_registry` (`lesson_id` PK, `course_id`, `required_for_completion`, `published`, `synced_at`) so progress calculations validate lesson IDs and count **only required published lessons** without any reverse Feign call to `content-service`.


---

## 5. Phase 6 Migrations (`learnsphere_assessments` V1–V2 & `learnsphere_enrollments` V3)

- **`learnsphere_assessments` (`V1__create_assignments_schema.sql`):** `assessment_files`, `assignments`, `assignment_attachments`, `assignment_submissions` (`UNIQUE(assignment_id, student_id, attempt_number)`), `submission_attachments`, `submission_grades`, `submission_history`, `assessment_sync_queue`.
- **`learnsphere_assessments` (`V2__create_quizzes_schema.sql`):** `quizzes`, `quiz_versions` (immutable published question/option snapshots), `quiz_questions`, `question_options`, `quiz_attempts` (`UNIQUE(quiz_id, student_id, attempt_number)`), `quiz_attempt_answers` (`UNIQUE(attempt_id, question_id)`).
- **`learnsphere_enrollments` (`V3__add_assessments_and_completion.sql`):** Added `lesson_progress_percentage`, `completed_assignments_count`, `total_assignments_snapshot`, `completed_quizzes_count`, `total_quizzes_snapshot`, `curriculum_version`, `assessments_synced` on `enrollments`; created `course_assessment_registry`, `course_assessment_sync_state`, `student_assessment_completions` (`UNIQUE(enrollment_id, assessment_id)`), and `course_completion_history`.


---

## 6. Phase 7 Migration (`learnsphere_certificates` V1)
- `certificates` (`UNIQUE(student_id, course_id)`, `UNIQUE(certificate_number)`, `UNIQUE(verification_code)`, `UNIQUE(storage_key)`, `CHAR(36)` UUIDs, `CHAR(64)` SHA-256 checksum, `notification_sent`, optimistic `@Version`).
- `certificate_audit_log` (`ISSUED`, `REVOKED`, `EMAIL_SENT`, `EMAIL_FAILED`).
