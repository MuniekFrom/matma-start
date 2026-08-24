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
        name = "learning_resume",
        uniqueConstraints = @UniqueConstraint(name = "uq_learning_resume_user", columnNames = "user_id")
)
public class LearningResumeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private LessonEntity lesson;

    @Column(name = "exercise_id", nullable = false, length = 100)
    private String exerciseId;

    @Column(name = "exercise_number", nullable = false)
    private Integer exerciseNumber;

    @Column(name = "total_exercises", nullable = false)
    private Integer totalExercises;

    @Column(name = "difficulty_mode", nullable = false, length = 20)
    private String difficultyMode;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LearningResumeEntity() {
    }

    public LearningResumeEntity(
            UserAccountEntity user,
            LessonEntity lesson,
            String exerciseId,
            int exerciseNumber,
            int totalExercises,
            String difficultyMode
    ) {
        this.user = user;
        this.lesson = lesson;
        update(exerciseId, exerciseNumber, totalExercises, difficultyMode);
    }

    public void update(String exerciseId, int exerciseNumber, int totalExercises, String difficultyMode) {
        this.exerciseId = exerciseId;
        this.exerciseNumber = exerciseNumber;
        this.totalExercises = totalExercises;
        this.difficultyMode = difficultyMode;
        this.updatedAt = Instant.now();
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

    public String getExerciseId() {
        return exerciseId;
    }

    public Integer getExerciseNumber() {
        return exerciseNumber;
    }

    public Integer getTotalExercises() {
        return totalExercises;
    }

    public String getDifficultyMode() {
        return difficultyMode;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
