package pl.matematykapodstawowka.progress.persistence;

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
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;

import java.time.Instant;

@Entity
@Table(
        name = "topic_results",
        uniqueConstraints = @UniqueConstraint(name = "uq_topic_results_user_topic", columnNames = {"user_id", "topic_id"})
)
public class TopicResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id", nullable = false)
    private TopicEntity topic;

    @Column(name = "best_score_percent", nullable = false)
    private Integer bestScorePercent;

    @Column(name = "correct_answers", nullable = false)
    private Integer correctAnswers;

    @Column(name = "total_exercises", nullable = false)
    private Integer totalExercises;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MedalType medal;

    @Column(nullable = false)
    private Integer attempts;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TopicResultEntity() {
    }

    public TopicResultEntity(
            UserAccountEntity user,
            TopicEntity topic,
            int scorePercent,
            int correctAnswers,
            int totalExercises,
            MedalType medal
    ) {
        this.user = user;
        this.topic = topic;
        this.bestScorePercent = scorePercent;
        this.correctAnswers = correctAnswers;
        this.totalExercises = totalExercises;
        this.medal = medal;
        this.attempts = 1;
        this.completedAt = Instant.now();
        this.updatedAt = this.completedAt;
    }

    public void recordResult(
            int scorePercent,
            int correctAnswers,
            int totalExercises,
            MedalType medal
    ) {
        this.attempts++;
        this.completedAt = Instant.now();
        this.updatedAt = this.completedAt;
        if (scorePercent >= this.bestScorePercent) {
            this.bestScorePercent = scorePercent;
            this.correctAnswers = correctAnswers;
            this.totalExercises = totalExercises;
            this.medal = medal;
        }
    }

    public String getTopicId() {
        return topic.getId();
    }

    public String getTopicTitle() {
        return topic.getTitle();
    }

    public Integer getGradeNumber() {
        return topic.getGradeNumber();
    }

    public Integer getBestScorePercent() {
        return bestScorePercent;
    }

    public MedalType getMedal() {
        return medal;
    }

    public Integer getAttempts() {
        return attempts;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
