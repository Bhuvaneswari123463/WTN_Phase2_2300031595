ALTER TABLE courses
    ADD COLUMN published_lesson_count INT NOT NULL DEFAULT 0 AFTER rating_count,
    ADD COLUMN content_ready BOOLEAN NOT NULL DEFAULT FALSE AFTER published_lesson_count;
