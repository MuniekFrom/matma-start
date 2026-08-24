ALTER TABLE exercises
    ADD COLUMN quality_status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED';

UPDATE exercises e
SET lesson_id = (
    SELECT l.id
    FROM lessons l
    WHERE l.topic_id = e.topic_id
    ORDER BY l.sort_order
    LIMIT 1
)
WHERE e.lesson_id IS NULL;

CREATE INDEX idx_exercises_quality_status ON exercises (quality_status);
