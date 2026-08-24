CREATE TABLE daily_plan_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    exercise_id VARCHAR(100) NOT NULL,
    plan_date DATE NOT NULL,
    item_order INTEGER NOT NULL,
    source VARCHAR(20) NOT NULL,
    reason VARCHAR(300) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_daily_plan_user_date_order UNIQUE (user_id, plan_date, item_order),
    CONSTRAINT uq_daily_plan_user_date_exercise UNIQUE (user_id, plan_date, exercise_id),
    CONSTRAINT fk_daily_plan_user FOREIGN KEY (user_id) REFERENCES app_users (id) ON DELETE CASCADE,
    CONSTRAINT fk_daily_plan_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE CASCADE
);

CREATE INDEX idx_daily_plan_user_date ON daily_plan_items (user_id, plan_date);
