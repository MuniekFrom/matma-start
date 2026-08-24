CREATE TABLE point_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    event_key VARCHAR(180) NOT NULL,
    points INTEGER NOT NULL,
    title VARCHAR(140) NOT NULL,
    description VARCHAR(400) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_point_event_user_type_key UNIQUE (user_id, event_type, event_key),
    CONSTRAINT fk_point_events_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_point_events_user_created
    ON point_events (user_id, created_at);

