package pl.matematykapodstawowka.curriculum.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class LessonKeyTerm {

    @Column(name = "term_text", nullable = false, length = 255)
    private String term;

    @Column(nullable = false, length = 1500)
    private String definition;

    protected LessonKeyTerm() {
    }

    public LessonKeyTerm(String term, String definition) {
        this.term = term;
        this.definition = definition;
    }

    public String getTerm() {
        return term;
    }

    public String getDefinition() {
        return definition;
    }
}
