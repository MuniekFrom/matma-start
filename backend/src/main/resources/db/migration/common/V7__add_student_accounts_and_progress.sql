CREATE TABLE app_users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) NOT NULL,
    nickname VARCHAR(32) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    grade_number INTEGER NOT NULL,
    role VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_app_users_email UNIQUE (email),
    CONSTRAINT uq_app_users_nickname UNIQUE (nickname),
    CONSTRAINT fk_app_users_grade
        FOREIGN KEY (grade_number) REFERENCES school_grades (grade_number)
);

CREATE TABLE exercise_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    exercise_id VARCHAR(100) NOT NULL,
    submitted_answer VARCHAR(500) NOT NULL,
    correct BOOLEAN NOT NULL,
    attempt_number INTEGER NOT NULL,
    hint_used BOOLEAN NOT NULL,
    solution_revealed BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_exercise_attempts_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_exercise_attempts_exercise
        FOREIGN KEY (exercise_id) REFERENCES exercises (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_exercise_attempts_user_date ON exercise_attempts (user_id, created_at);
CREATE INDEX idx_exercise_attempts_exercise ON exercise_attempts (exercise_id);

CREATE TABLE lesson_progress (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    lesson_id VARCHAR(100) NOT NULL,
    latest_difficulty_mode VARCHAR(20) NOT NULL,
    best_score_percent INTEGER NOT NULL,
    correct_answers INTEGER NOT NULL,
    total_exercises INTEGER NOT NULL,
    first_try_answers INTEGER NOT NULL,
    assisted_answers INTEGER NOT NULL,
    review_answers INTEGER NOT NULL,
    sessions_completed INTEGER NOT NULL,
    completed_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_lesson_progress_user_lesson UNIQUE (user_id, lesson_id),
    CONSTRAINT fk_lesson_progress_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_lesson_progress_lesson
        FOREIGN KEY (lesson_id) REFERENCES lessons (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_lesson_progress_user_updated ON lesson_progress (user_id, updated_at);

CREATE TABLE topic_results (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    topic_id VARCHAR(80) NOT NULL,
    best_score_percent INTEGER NOT NULL,
    correct_answers INTEGER NOT NULL,
    total_exercises INTEGER NOT NULL,
    medal VARCHAR(20) NOT NULL,
    attempts INTEGER NOT NULL,
    completed_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_topic_results_user_topic UNIQUE (user_id, topic_id),
    CONSTRAINT fk_topic_results_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_topic_results_topic
        FOREIGN KEY (topic_id) REFERENCES topics (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_topic_results_user_updated ON topic_results (user_id, updated_at);
