CREATE TABLE diagnostic_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    grade_number INTEGER NOT NULL,
    requested_question_count INTEGER NOT NULL,
    answered_question_count INTEGER NOT NULL DEFAULT 0,
    correct_answers INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    summary VARCHAR(2000),
    started_at TIMESTAMP(6) NOT NULL,
    completed_at TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_diagnostic_session_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_diagnostic_session_grade
        FOREIGN KEY (grade_number) REFERENCES school_grades (grade_number)
);

CREATE INDEX idx_diagnostic_session_user_completed
    ON diagnostic_sessions (user_id, status, completed_at);

CREATE TABLE diagnostic_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    session_id BIGINT NOT NULL,
    exercise_id VARCHAR(100) NOT NULL,
    question_order INTEGER NOT NULL,
    submitted_answer VARCHAR(500),
    correct BOOLEAN,
    answered_at TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_diagnostic_item_session_order UNIQUE (session_id, question_order),
    CONSTRAINT uq_diagnostic_item_session_exercise UNIQUE (session_id, exercise_id),
    CONSTRAINT fk_diagnostic_item_session
        FOREIGN KEY (session_id) REFERENCES diagnostic_sessions (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_diagnostic_item_exercise
        FOREIGN KEY (exercise_id) REFERENCES exercises (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_diagnostic_item_session
    ON diagnostic_items (session_id, question_order);
