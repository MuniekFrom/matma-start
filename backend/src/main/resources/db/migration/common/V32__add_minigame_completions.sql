CREATE TABLE minigame_completions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  game_id VARCHAR(60) NOT NULL,
  completed_at TIMESTAMP NOT NULL,
  CONSTRAINT uq_minigame_completion_user_game UNIQUE (user_id, game_id),
  CONSTRAINT fk_minigame_completion_user FOREIGN KEY (user_id) REFERENCES app_users (id) ON DELETE CASCADE
);