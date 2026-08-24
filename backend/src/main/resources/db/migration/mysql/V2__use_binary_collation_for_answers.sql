ALTER TABLE exercise_accepted_answers
    MODIFY COLUMN answer VARCHAR(255)
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_bin
    NOT NULL;
