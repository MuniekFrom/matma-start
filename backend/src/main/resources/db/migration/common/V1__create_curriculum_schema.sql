CREATE TABLE school_grades (
    grade_number INTEGER NOT NULL,
    name VARCHAR(50) NOT NULL,
    PRIMARY KEY (grade_number)
);

CREATE TABLE topics (
    id VARCHAR(80) NOT NULL,
    grade_number INTEGER NOT NULL,
    sort_order INTEGER NOT NULL,
    title VARCHAR(255) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_topics_grade
        FOREIGN KEY (grade_number) REFERENCES school_grades (grade_number)
        ON DELETE CASCADE
);

CREATE INDEX idx_topics_grade_order ON topics (grade_number, sort_order);

CREATE TABLE lessons (
    id VARCHAR(100) NOT NULL,
    topic_id VARCHAR(80) NOT NULL,
    sort_order INTEGER NOT NULL,
    title VARCHAR(255) NOT NULL,
    introduction VARCHAR(3000) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_lessons_topic
        FOREIGN KEY (topic_id) REFERENCES topics (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_lessons_topic_order ON lessons (topic_id, sort_order);

CREATE TABLE lesson_steps (
    lesson_id VARCHAR(100) NOT NULL,
    sort_order INTEGER NOT NULL,
    content VARCHAR(3000) NOT NULL,
    PRIMARY KEY (lesson_id, sort_order),
    CONSTRAINT fk_lesson_steps_lesson
        FOREIGN KEY (lesson_id) REFERENCES lessons (id)
        ON DELETE CASCADE
);

CREATE TABLE lesson_examples (
    lesson_id VARCHAR(100) NOT NULL,
    sort_order INTEGER NOT NULL,
    content VARCHAR(3000) NOT NULL,
    PRIMARY KEY (lesson_id, sort_order),
    CONSTRAINT fk_lesson_examples_lesson
        FOREIGN KEY (lesson_id) REFERENCES lessons (id)
        ON DELETE CASCADE
);

CREATE TABLE exercises (
    id VARCHAR(100) NOT NULL,
    topic_id VARCHAR(80) NOT NULL,
    sort_order INTEGER NOT NULL,
    instruction VARCHAR(500) NOT NULL,
    question VARCHAR(2000) NOT NULL,
    difficulty VARCHAR(30) NOT NULL,
    hint VARCHAR(2000) NOT NULL,
    explanation VARCHAR(3000) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_exercises_topic
        FOREIGN KEY (topic_id) REFERENCES topics (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_exercises_topic_order ON exercises (topic_id, sort_order);

CREATE TABLE exercise_accepted_answers (
    exercise_id VARCHAR(100) NOT NULL,
    answer VARCHAR(255) NOT NULL,
    PRIMARY KEY (exercise_id, answer),
    CONSTRAINT fk_exercise_answers_exercise
        FOREIGN KEY (exercise_id) REFERENCES exercises (id)
        ON DELETE CASCADE
);
