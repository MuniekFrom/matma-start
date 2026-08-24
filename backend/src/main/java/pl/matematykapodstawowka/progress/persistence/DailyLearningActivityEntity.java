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

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "daily_learning_activity",
        uniqueConstraints = @UniqueConstraint(name = "uq_daily_learning_activity_user_date", columnNames = {"user_id", "activity_date"})
)
public class DailyLearningActivityEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @Column(name = "activity_date", nullable = false)
    private LocalDate activityDate;

    @Column(name = "exercise_attempts", nullable = false)
    private Integer exerciseAttempts;

    @Column(name = "correct_attempts", nullable = false)
    private Integer correctAttempts;

    @Column(name = "completed_lessons", nullable = false)
    private Integer completedLessons;

    @Column(name = "completed_tests", nullable = false)
    private Integer completedTests;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DailyLearningActivityEntity() {
    }

    public DailyLearningActivityEntity(UserAccountEntity user, LocalDate activityDate) {
        this.user = user;
        this.activityDate = activityDate;
        this.exerciseAttempts = 0;
        this.correctAttempts = 0;
        this.completedLessons = 0;
        this.completedTests = 0;
        this.updatedAt = Instant.now();
    }

    public void recordExercise(boolean correct) {
        exerciseAttempts++;
        if (correct) correctAttempts++;
        updatedAt = Instant.now();
    }

    public void recordLesson() {
        completedLessons++;
        updatedAt = Instant.now();
    }

    public void recordTest() {
        completedTests++;
        updatedAt = Instant.now();
    }

    public LocalDate getActivityDate() {
        return activityDate;
    }

    public Integer getExerciseAttempts() {
        return exerciseAttempts;
    }

    public Integer getCorrectAttempts() {
        return correctAttempts;
    }

    public Integer getCompletedLessons() {
        return completedLessons;
    }

    public Integer getCompletedTests() {
        return completedTests;
    }
}
