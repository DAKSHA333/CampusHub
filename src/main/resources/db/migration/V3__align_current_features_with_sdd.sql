ALTER TABLE professors
    ADD COLUMN sample_data BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE reviews
    ADD CONSTRAINT uk_reviews_user_professor_course UNIQUE (user_id, professor_id, course_id);
