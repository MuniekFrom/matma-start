package pl.matematykapodstawowka.mistakebook.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;

import java.time.Instant;

@Entity
@Table(
        name = "mistake_notebook_entries",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_mistake_notebook_user_exercise",
                columnNames = {"user_id", "exercise_id"}
        )
)
public class MistakeNotebookEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private ExerciseEntity exercise;

    @Column(name = "last_submitted_answer", nullable = false, length = 500)
    private String lastSubmittedAnswer;

    @Column(name = "mistake_count", nullable = false)
    private Integer mistakeCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MistakeSource source;

    @Column(name = "first_mistake_at", nullable = false)
    private Instant firstMistakeAt;

    @Column(name = "last_mistake_at", nullable = false)
    private Instant lastMistakeAt;

    @Column(nullable = false)
    private boolean resolved;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolution_exercise_id")
    private ExerciseEntity resolutionExercise;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MistakeNotebookEntryEntity() {
    }

    public MistakeNotebookEntryEntity(
            UserAccountEntity user,
            ExerciseEntity exercise,
            String submittedAnswer,
            MistakeSource source
    ) {
        Instant now = Instant.now();
        this.user = user;
        this.exercise = exercise;
        this.lastSubmittedAnswer = submittedAnswer;
        this.mistakeCount = 1;
        this.source = source;
        this.firstMistakeAt = now;
        this.lastMistakeAt = now;
        this.resolved = false;
        this.updatedAt = now;
    }

    public void recordMistake(String submittedAnswer, MistakeSource source) {
        Instant now = Instant.now();
        this.lastSubmittedAnswer = submittedAnswer;
        this.mistakeCount++;
        this.source = source;
        this.lastMistakeAt = now;
        this.resolved = false;
        this.resolvedAt = null;
        this.resolutionExercise = null;
        this.updatedAt = now;
    }

    public void resolve(ExerciseEntity resolutionExercise) {
        this.resolved = true;
        this.resolvedAt = Instant.now();
        this.resolutionExercise = resolutionExercise;
        this.updatedAt = this.resolvedAt;
    }

    public void reopen() {
        this.resolved = false;
        this.resolvedAt = null;
        this.resolutionExercise = null;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public UserAccountEntity getUser() { return user; }
    public ExerciseEntity getExercise() { return exercise; }
    public String getLastSubmittedAnswer() { return lastSubmittedAnswer; }
    public Integer getMistakeCount() { return mistakeCount; }
    public MistakeSource getSource() { return source; }
    public Instant getFirstMistakeAt() { return firstMistakeAt; }
    public Instant getLastMistakeAt() { return lastMistakeAt; }
    public boolean isResolved() { return resolved; }
    public Instant getResolvedAt() { return resolvedAt; }
    public ExerciseEntity getResolutionExercise() { return resolutionExercise; }
    public Instant getUpdatedAt() { return updatedAt; }
}
