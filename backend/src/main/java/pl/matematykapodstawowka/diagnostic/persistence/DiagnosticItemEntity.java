package pl.matematykapodstawowka.diagnostic.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;

import java.time.Instant;

@Entity
@Table(name = "diagnostic_items")
public class DiagnosticItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private DiagnosticSessionEntity session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private ExerciseEntity exercise;

    @Column(name = "question_order", nullable = false)
    private Integer questionOrder;

    @Column(name = "submitted_answer", length = 500)
    private String submittedAnswer;

    @Column
    private Boolean correct;

    @Column(name = "answered_at")
    private Instant answeredAt;

    protected DiagnosticItemEntity() {
    }

    public DiagnosticItemEntity(DiagnosticSessionEntity session, ExerciseEntity exercise, int questionOrder) {
        this.session = session;
        this.exercise = exercise;
        this.questionOrder = questionOrder;
    }

    public void recordAnswer(String submittedAnswer, boolean correct) {
        this.submittedAnswer = submittedAnswer;
        this.correct = correct;
        this.answeredAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getExerciseId() { return exercise.getId(); }
    public String getTopicId() { return exercise.getTopicId(); }
    public String getLessonId() { return exercise.getLessonId(); }
    public String getInstruction() { return exercise.getInstruction(); }
    public String getQuestion() { return exercise.getQuestion(); }
    public String getDifficulty() { return exercise.getDifficulty(); }
    public String getHint() { return exercise.getHint(); }
    public String getExplanation() { return exercise.getExplanation(); }
    public ExerciseEntity getExercise() { return exercise; }
    public Integer getQuestionOrder() { return questionOrder; }
    public String getSubmittedAnswer() { return submittedAnswer; }
    public Boolean getCorrect() { return correct; }
}
