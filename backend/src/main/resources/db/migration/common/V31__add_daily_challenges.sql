CREATE TABLE daily_challenges (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    challenge_date DATE NOT NULL,
    exercise_id VARCHAR(100) NOT NULL,
    grade_number INT NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    attempts INT NOT NULL DEFAULT 0,
    CONSTRAINT uq_daily_challenge_user_date UNIQUE (user_id, challenge_date),
    CONSTRAINT fk_daily_challenge_user FOREIGN KEY (user_id) REFERENCES app_users (id) ON DELETE CASCADE,
    CONSTRAINT fk_daily_challenge_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id)
);
