CREATE TABLE mistake_notebook_entries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    exercise_id VARCHAR(100) NOT NULL,
    last_submitted_answer VARCHAR(500) NOT NULL,
    mistake_count INTEGER NOT NULL,
    source VARCHAR(20) NOT NULL,
    first_mistake_at TIMESTAMP(6) NOT NULL,
    last_mistake_at TIMESTAMP(6) NOT NULL,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    resolved_at TIMESTAMP(6),
    resolution_exercise_id VARCHAR(100),
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_mistake_notebook_user_exercise UNIQUE (user_id, exercise_id),
    CONSTRAINT fk_mistake_notebook_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_mistake_notebook_exercise
        FOREIGN KEY (exercise_id) REFERENCES exercises (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_mistake_notebook_resolution_exercise
        FOREIGN KEY (resolution_exercise_id) REFERENCES exercises (id)
        ON DELETE SET NULL
);

CREATE INDEX idx_mistake_notebook_user_status_date
    ON mistake_notebook_entries (user_id, resolved, last_mistake_at);

INSERT INTO mistake_notebook_entries (
    user_id,
    exercise_id,
    last_submitted_answer,
    mistake_count,
    source,
    first_mistake_at,
    last_mistake_at,
    resolved,
    resolved_at,
    resolution_exercise_id,
    updated_at
)
SELECT
    last_wrong.user_id,
    last_wrong.exercise_id,
    last_wrong.submitted_answer,
    mistake_stats.mistake_count,
    CASE WHEN exercise.exercise_type = 'TEST' THEN 'FINAL_TEST' ELSE 'PRACTICE' END,
    mistake_stats.first_mistake_at,
    mistake_stats.last_mistake_at,
    CASE WHEN latest_attempt.correct = TRUE THEN TRUE ELSE FALSE END,
    CASE WHEN latest_attempt.correct = TRUE THEN latest_attempt.created_at ELSE NULL END,
    CASE WHEN latest_attempt.correct = TRUE THEN latest_attempt.exercise_id ELSE NULL END,
    latest_attempt.created_at
FROM (
    SELECT ranked_wrong.user_id, ranked_wrong.exercise_id, ranked_wrong.submitted_answer
    FROM (
        SELECT
            attempt.user_id,
            attempt.exercise_id,
            attempt.submitted_answer,
            ROW_NUMBER() OVER (
                PARTITION BY attempt.user_id, attempt.exercise_id
                ORDER BY attempt.created_at DESC, attempt.id DESC
            ) AS row_position
        FROM exercise_attempts attempt
        WHERE attempt.correct = FALSE
    ) ranked_wrong
    WHERE ranked_wrong.row_position = 1
) last_wrong
JOIN (
    SELECT
        attempt.user_id,
        attempt.exercise_id,
        COUNT(*) AS mistake_count,
        MIN(attempt.created_at) AS first_mistake_at,
        MAX(attempt.created_at) AS last_mistake_at
    FROM exercise_attempts attempt
    WHERE attempt.correct = FALSE
    GROUP BY attempt.user_id, attempt.exercise_id
) mistake_stats
    ON mistake_stats.user_id = last_wrong.user_id
    AND mistake_stats.exercise_id = last_wrong.exercise_id
JOIN (
    SELECT ranked_attempt.user_id, ranked_attempt.exercise_id, ranked_attempt.correct, ranked_attempt.created_at
    FROM (
        SELECT
            attempt.user_id,
            attempt.exercise_id,
            attempt.correct,
            attempt.created_at,
            ROW_NUMBER() OVER (
                PARTITION BY attempt.user_id, attempt.exercise_id
                ORDER BY attempt.created_at DESC, attempt.id DESC
            ) AS row_position
        FROM exercise_attempts attempt
    ) ranked_attempt
    WHERE ranked_attempt.row_position = 1
) latest_attempt
    ON latest_attempt.user_id = last_wrong.user_id
    AND latest_attempt.exercise_id = last_wrong.exercise_id
JOIN exercises exercise ON exercise.id = last_wrong.exercise_id;
