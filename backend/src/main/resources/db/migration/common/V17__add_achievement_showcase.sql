CREATE TABLE achievement_showcase (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    achievement_id VARCHAR(60) NOT NULL,
    display_order INTEGER NOT NULL,
    selected_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_achievement_showcase_user_medal UNIQUE (user_id, achievement_id),
    CONSTRAINT uq_achievement_showcase_user_position UNIQUE (user_id, display_order),
    CONSTRAINT fk_achievement_showcase_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_achievement_showcase_user_order
    ON achievement_showcase (user_id, display_order);
