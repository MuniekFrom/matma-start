CREATE TABLE math_help_requests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    question VARCHAR(1000) NOT NULL,
    topic VARCHAR(40) NOT NULL,
    response_title VARCHAR(255) NOT NULL,
    steps_text TEXT NOT NULL,
    answer VARCHAR(500) NOT NULL,
    similar_question VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_math_help_requests_user FOREIGN KEY (user_id) REFERENCES app_users (id) ON DELETE CASCADE
);
CREATE INDEX idx_math_help_requests_user_date ON math_help_requests (user_id, created_at);
