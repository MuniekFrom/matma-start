package pl.matematykapodstawowka.curriculum.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "lesson_enrichments")
public class LessonEnrichmentEntity {

    @Id
    @Column(name = "lesson_id", nullable = false, length = 100)
    private String lessonId;

    @ElementCollection
    @CollectionTable(name = "lesson_prerequisites", joinColumns = @JoinColumn(name = "lesson_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "content", nullable = false, length = 1000)
    private List<String> prerequisites = new ArrayList<>();

    @Column(name = "concept_explanation", nullable = false, length = 3000)
    private String conceptExplanation;

    @ElementCollection
    @CollectionTable(name = "lesson_key_terms", joinColumns = @JoinColumn(name = "lesson_id"))
    @OrderColumn(name = "sort_order")
    private List<LessonKeyTerm> keyTerms = new ArrayList<>();

    @Column(name = "real_life_context", nullable = false, length = 2000)
    private String realLifeContext;

    @Column(name = "why_it_works", nullable = false, length = 3000)
    private String whyItWorks;

    @Column(name = "quick_check_question", nullable = false, length = 2000)
    private String quickCheckQuestion;

    @Column(name = "quick_check_answer", nullable = false, length = 3000)
    private String quickCheckAnswer;

    protected LessonEnrichmentEntity() {
    }

    public LessonEnrichmentEntity(
            String lessonId,
            List<String> prerequisites,
            String conceptExplanation,
            List<LessonKeyTerm> keyTerms,
            String realLifeContext,
            String whyItWorks,
            String quickCheckQuestion,
            String quickCheckAnswer
    ) {
        this.lessonId = lessonId;
        this.prerequisites = new ArrayList<>(prerequisites);
        this.conceptExplanation = conceptExplanation;
        this.keyTerms = new ArrayList<>(keyTerms);
        this.realLifeContext = realLifeContext;
        this.whyItWorks = whyItWorks;
        this.quickCheckQuestion = quickCheckQuestion;
        this.quickCheckAnswer = quickCheckAnswer;
    }

    public List<String> getPrerequisites() { return List.copyOf(prerequisites); }
    public String getConceptExplanation() { return conceptExplanation; }
    public List<LessonKeyTerm> getKeyTerms() { return List.copyOf(keyTerms); }
    public String getRealLifeContext() { return realLifeContext; }
    public String getWhyItWorks() { return whyItWorks; }
    public String getQuickCheckQuestion() { return quickCheckQuestion; }
    public String getQuickCheckAnswer() { return quickCheckAnswer; }

    public void updateContent(
            List<String> prerequisites,
            String conceptExplanation,
            List<LessonKeyTerm> keyTerms,
            String realLifeContext,
            String whyItWorks,
            String quickCheckQuestion,
            String quickCheckAnswer
    ) {
        this.prerequisites.clear();
        this.prerequisites.addAll(prerequisites);
        this.conceptExplanation = conceptExplanation;
        this.keyTerms.clear();
        this.keyTerms.addAll(keyTerms);
        this.realLifeContext = realLifeContext;
        this.whyItWorks = whyItWorks;
        this.quickCheckQuestion = quickCheckQuestion;
        this.quickCheckAnswer = quickCheckAnswer;
    }
}
