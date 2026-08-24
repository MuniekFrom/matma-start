CREATE TABLE request_rate_limits (
    limit_key_hash VARCHAR(64) PRIMARY KEY,
    action_name VARCHAR(40) NOT NULL,
    scope_name VARCHAR(20) NOT NULL,
    request_count INTEGER NOT NULL,
    window_started_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL
);

CREATE INDEX idx_request_rate_limits_updated_at ON request_rate_limits (updated_at);
