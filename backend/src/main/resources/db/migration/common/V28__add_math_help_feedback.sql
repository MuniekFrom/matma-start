CREATE TABLE math_help_feedback (
    id BIGINT NOT NULL AUTO_INCREMENT,
    request_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    feedback_type VARCHAR(40) NOT NULL,
    question VARCHAR(1000) NOT NULL,
    given_answer VARCHAR(500) NOT NULL,
    comment VARCHAR(500),
    reported_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_math_help_feedback_request_user UNIQUE (request_id, user_id),
    CONSTRAINT fk_math_help_feedback_user FOREIGN KEY (user_id) REFERENCES app_users (id) ON DELETE CASCADE
);
CREATE INDEX idx_math_help_feedback_type_date ON math_help_feedback (feedback_type, reported_at);
