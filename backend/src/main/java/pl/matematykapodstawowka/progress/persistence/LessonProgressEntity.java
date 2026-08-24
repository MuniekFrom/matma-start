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
import jakarta.persistence.UniqueConstraint;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;

import java.time.Instant;

@Entity
@Table(
        name = "lesson_progress",
        uniqueConstraints = @UniqueConstraint(name = "uq_lesson_progress_user_lesson", columnNames = {"user_id", "lesson_id"})
)
public class LessonProgressEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private LessonEntity lesson;

    @Column(name = "latest_difficulty_mode", nullable = false, length = 20)
    private String latestDifficultyMode;

    @Column(name = "best_score_percent", nullable = false)
    private Integer bestScorePercent;

    @Column(name = "correct_answers", nullable = false)
    private Integer correctAnswers;

    @Column(name = "total_exercises", nullable = false)
    private Integer totalExercises;

    @Column(name = "first_try_answers", nullable = false)
    private Integer firstTryAnswers;

    @Column(name = "assisted_answers", nullable = false)
    private Integer assistedAnswers;

    @Column(name = "review_answers", nullable = false)
    private Integer reviewAnswers;

    @Column(name = "sessions_completed", nullable = false)
    private Integer sessionsCompleted;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LessonProgressEntity() {
    }

    public LessonProgressEntity(
            UserAccountEntity user,
            LessonEntity lesson,
            String difficultyMode,
            int scorePercent,
            int correctAnswers,
            int totalExercises,
            int firstTryAnswers,
            int assistedAnswers,
            int reviewAnswers
    ) {
        this.user = user;
        this.lesson = lesson;
        this.latestDifficultyMode = difficultyMode;
        this.bestScorePercent = scorePercent;
        this.correctAnswers = correctAnswers;
        this.totalExercises = totalExercises;
        this.firstTryAnswers = firstTryAnswers;
        this.assistedAnswers = assistedAnswers;
        this.reviewAnswers = reviewAnswers;
        this.sessionsCompleted = 1;
        this.completedAt = Instant.now();
        this.updatedAt = this.completedAt;
    }

    public void recordSession(
            String difficultyMode,
            int scorePercent,
            int correctAnswers,
            int totalExercises,
            int firstTryAnswers,
            int assistedAnswers,
            int reviewAnswers
    ) {
        this.latestDifficultyMode = difficultyMode;
        this.sessionsCompleted++;
        this.completedAt = Instant.now();
        this.updatedAt = this.completedAt;

        if (scorePercent >= this.bestScorePercent) {
            this.bestScorePercent = scorePercent;
            this.correctAnswers = correctAnswers;
            this.totalExercises = totalExercises;
            this.firstTryAnswers = firstTryAnswers;
            this.assistedAnswers = assistedAnswers;
            this.reviewAnswers = reviewAnswers;
        }
    }

    public String getLessonId() {
        return lesson.getId();
    }

    public String getLessonTitle() {
        return lesson.getTitle();
    }

    public String getTopicId() {
        return lesson.getTopicId();
    }

    public String getLatestDifficultyMode() {
        return latestDifficultyMode;
    }

    public Integer getBestScorePercent() {
        return bestScorePercent;
    }

    public Integer getSessionsCompleted() {
        return sessionsCompleted;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
