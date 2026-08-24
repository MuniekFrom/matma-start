ALTER TABLE exercises
    ADD COLUMN exercise_type VARCHAR(20) NOT NULL DEFAULT 'TEST';

INSERT INTO exercises (
    id, topic_id, lesson_id, sort_order, instruction, question,
    difficulty, hint, explanation, exercise_type
)
SELECT
    CONCAT('practice-', id), topic_id, lesson_id, sort_order, instruction, question,
    difficulty, hint, explanation, 'PRACTICE'
FROM exercises
WHERE exercise_type = 'TEST';

INSERT INTO exercise_accepted_answers (exercise_id, answer)
SELECT CONCAT('practice-', exercise_id), answer
FROM exercise_accepted_answers
WHERE exercise_id NOT LIKE 'practice-%';

CREATE INDEX idx_exercises_topic_type_order
    ON exercises (topic_id, exercise_type, sort_order);

CREATE INDEX idx_exercises_lesson_type_order
    ON exercises (lesson_id, exercise_type, sort_order);
