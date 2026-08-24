ALTER TABLE exercises
    ADD COLUMN lesson_id VARCHAR(100) NULL;

ALTER TABLE exercises
    ADD CONSTRAINT fk_exercises_lesson
        FOREIGN KEY (lesson_id) REFERENCES lessons (id)
        ON DELETE SET NULL;

CREATE INDEX idx_exercises_lesson_order ON exercises (lesson_id, sort_order);
