package pl.matematykapodstawowka.review.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import java.time.LocalDate;

@Entity
@Table(
        name = "spaced_repetition_states",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_spaced_repetition_user_exercise",
                columnNames = {"user_id", "exercise_id"}
        )
)
public class SpacedRepetitionStateEntity {

    private static final int[] INTERVAL_DAYS = {1, 3, 7, 14};

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private ExerciseEntity exercise;

    @Column(name = "interval_stage", nullable = false)
    private Integer intervalStage;

    @Column(name = "correct_streak", nullable = false)
    private Integer correctStreak;

    @Column(name = "last_answer_correct", nullable = false)
    private boolean lastAnswerCorrect;

    @Column(name = "last_reviewed_on", nullable = false)
    private LocalDate lastReviewedOn;

    @Column(name = "next_review_on", nullable = false)
    private LocalDate nextReviewOn;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SpacedRepetitionStateEntity() {
    }

    public SpacedRepetitionStateEntity(
            UserAccountEntity user,
            ExerciseEntity exercise,
            boolean correct,
            LocalDate reviewDate
    ) {
        this.user = user;
        this.exercise = exercise;
        this.intervalStage = 0;
        this.correctStreak = 0;
        this.createdAt = Instant.now();
        recordAnswer(correct, reviewDate);
    }

    public void recordAnswer(boolean correct, LocalDate reviewDate) {
        if (!correct) {
            intervalStage = 0;
            correctStreak = 0;
        } else if (lastReviewedOn == null) {
            intervalStage = 0;
            correctStreak = 1;
        } else if (lastReviewedOn.equals(reviewDate)) {
            // Kilka prób tego samego dnia nie może sztucznie przeskoczyć całego harmonogramu.
            if (!lastAnswerCorrect) {
                intervalStage = 0;
                correctStreak = 1;
            }
        } else {
            intervalStage = Math.min(intervalStage + 1, INTERVAL_DAYS.length - 1);
            correctStreak++;
        }

        lastAnswerCorrect = correct;
        lastReviewedOn = reviewDate;
        nextReviewOn = reviewDate.plusDays(getIntervalDays());
        updatedAt = Instant.now();
    }

    public Long getUserId() { return user.getId(); }
    public ExerciseEntity getExercise() { return exercise; }
    public String getExerciseId() { return exercise.getId(); }
    public int getIntervalStage() { return intervalStage; }
    public int getIntervalDays() { return INTERVAL_DAYS[intervalStage]; }
    public int getCorrectStreak() { return correctStreak; }
    public boolean isLastAnswerCorrect() { return lastAnswerCorrect; }
    public LocalDate getLastReviewedOn() { return lastReviewedOn; }
    public LocalDate getNextReviewOn() { return nextReviewOn; }
    public Instant getUpdatedAt() { return updatedAt; }
}
