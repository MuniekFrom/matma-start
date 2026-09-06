ALTER TABLE math_help_requests
    ADD COLUMN deleted_at TIMESTAMP(6) NULL;

CREATE INDEX idx_math_help_requests_user_visible_date
    ON math_help_requests (user_id, deleted_at, created_at);
