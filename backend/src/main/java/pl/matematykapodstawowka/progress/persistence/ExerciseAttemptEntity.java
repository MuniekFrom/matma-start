package pl.matematykapodstawowka.progress.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;

import java.time.Instant;

@Entity
@Table(name = "exercise_attempts")
public class ExerciseAttemptEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private ExerciseEntity exercise;

    @Column(name = "submitted_answer", nullable = false, length = 500)
    private String submittedAnswer;

    @Column(nullable = false)
    private boolean correct;

    @Column(name = "attempt_number", nullable = false)
    private Integer attemptNumber;

    @Column(name = "hint_used", nullable = false)
    private boolean hintUsed;

    @Column(name = "solution_revealed", nullable = false)
    private boolean solutionRevealed;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ExerciseAttemptEntity() {
    }

    public ExerciseAttemptEntity(
            UserAccountEntity user,
            ExerciseEntity exercise,
            String submittedAnswer,
            boolean correct,
            int attemptNumber,
            boolean hintUsed,
            boolean solutionRevealed
    ) {
        this.user = user;
        this.exercise = exercise;
        this.submittedAnswer = submittedAnswer;
        this.correct = correct;
        this.attemptNumber = attemptNumber;
        this.hintUsed = hintUsed;
        this.solutionRevealed = solutionRevealed;
        this.createdAt = Instant.now();
    }

    public String getExerciseId() { return exercise.getId(); }
    public boolean isCorrect() { return correct; }
    public Integer getAttemptNumber() { return attemptNumber; }
    public boolean isHintUsed() { return hintUsed; }
    public boolean isSolutionRevealed() { return solutionRevealed; }
    public Instant getCreatedAt() { return createdAt; }
}
