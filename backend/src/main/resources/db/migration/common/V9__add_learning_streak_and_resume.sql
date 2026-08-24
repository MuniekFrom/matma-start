CREATE TABLE daily_learning_activity (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    activity_date DATE NOT NULL,
    exercise_attempts INTEGER NOT NULL DEFAULT 0,
    correct_attempts INTEGER NOT NULL DEFAULT 0,
    completed_lessons INTEGER NOT NULL DEFAULT 0,
    completed_tests INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_daily_learning_activity_user_date UNIQUE (user_id, activity_date),
    CONSTRAINT fk_daily_learning_activity_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_daily_learning_activity_user_date
    ON daily_learning_activity (user_id, activity_date);

CREATE TABLE learning_resume (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    lesson_id VARCHAR(100) NOT NULL,
    exercise_id VARCHAR(100) NOT NULL,
    exercise_number INTEGER NOT NULL,
    total_exercises INTEGER NOT NULL,
    difficulty_mode VARCHAR(20) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_learning_resume_user UNIQUE (user_id),
    CONSTRAINT fk_learning_resume_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_learning_resume_lesson
        FOREIGN KEY (lesson_id) REFERENCES lessons (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_learning_resume_exercise
        FOREIGN KEY (exercise_id) REFERENCES exercises (id)
        ON DELETE CASCADE
);
