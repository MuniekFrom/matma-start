CREATE TABLE lesson_enrichments (
    lesson_id VARCHAR(100) NOT NULL,
    concept_explanation VARCHAR(3000) NOT NULL,
    real_life_context VARCHAR(2000) NOT NULL,
    why_it_works VARCHAR(3000) NOT NULL,
    quick_check_question VARCHAR(2000) NOT NULL,
    quick_check_answer VARCHAR(3000) NOT NULL,
    PRIMARY KEY (lesson_id),
    CONSTRAINT fk_lesson_enrichment_lesson
        FOREIGN KEY (lesson_id) REFERENCES lessons (id)
        ON DELETE CASCADE
);

CREATE TABLE lesson_prerequisites (
    lesson_id VARCHAR(100) NOT NULL,
    sort_order INTEGER NOT NULL,
    content VARCHAR(1000) NOT NULL,
    PRIMARY KEY (lesson_id, sort_order),
    CONSTRAINT fk_lesson_prerequisites_lesson
        FOREIGN KEY (lesson_id) REFERENCES lesson_enrichments (lesson_id)
        ON DELETE CASCADE
);

CREATE TABLE lesson_key_terms (
    lesson_id VARCHAR(100) NOT NULL,
    sort_order INTEGER NOT NULL,
    term_text VARCHAR(255) NOT NULL,
    definition VARCHAR(1500) NOT NULL,
    PRIMARY KEY (lesson_id, sort_order),
    CONSTRAINT fk_lesson_key_terms_lesson
        FOREIGN KEY (lesson_id) REFERENCES lesson_enrichments (lesson_id)
        ON DELETE CASCADE
);
