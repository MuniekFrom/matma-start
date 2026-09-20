CREATE TABLE matura_training_progress (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    state_json MEDIUMTEXT NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_matura_training_progress_user UNIQUE (user_id),
    CONSTRAINT fk_matura_training_progress_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE
);
