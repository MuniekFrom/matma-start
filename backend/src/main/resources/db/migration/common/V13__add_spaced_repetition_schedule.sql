CREATE TABLE spaced_repetition_states (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    exercise_id VARCHAR(100) NOT NULL,
    interval_stage INTEGER NOT NULL,
    correct_streak INTEGER NOT NULL,
    last_answer_correct BOOLEAN NOT NULL,
    last_reviewed_on DATE NOT NULL,
    next_review_on DATE NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_spaced_repetition_user_exercise UNIQUE (user_id, exercise_id),
    CONSTRAINT fk_spaced_repetition_user FOREIGN KEY (user_id) REFERENCES app_users (id) ON DELETE CASCADE,
    CONSTRAINT fk_spaced_repetition_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE CASCADE
);

CREATE INDEX idx_spaced_repetition_due ON spaced_repetition_states (user_id, next_review_on);
