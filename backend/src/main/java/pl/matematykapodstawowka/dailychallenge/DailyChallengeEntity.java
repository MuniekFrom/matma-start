package pl.matematykapodstawowka.dailychallenge;
import jakarta.persistence.*;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import java.time.LocalDate;
@Entity
@Table(name = "daily_challenges", uniqueConstraints = @UniqueConstraint(name = "uq_daily_challenge_user_date", columnNames = {"user_id", "challenge_date"}))
public class DailyChallengeEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false) private UserAccountEntity user;
    @Column(name = "challenge_date", nullable = false) private LocalDate challengeDate;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false) private ExerciseEntity exercise;
    @Column(name = "grade_number", nullable = false) private int gradeNumber;
    @Column(nullable = false) private boolean completed;
    @Column(nullable = false) private int attempts;
    protected DailyChallengeEntity() {}
    public DailyChallengeEntity(UserAccountEntity user, LocalDate date, ExerciseEntity exercise) {
        this.user = user; this.challengeDate = date; replaceExercise(exercise);
    }
    public void replaceExercise(ExerciseEntity exercise) {
        if (completed) throw new IllegalStateException("Zadanie zostało już zaliczone.");
        this.exercise = exercise; this.gradeNumber = exercise.getTopic().getGradeNumber(); this.attempts = 0;
    }
    public void recordAnswer(boolean correct) { attempts++; completed = correct; }
    public ExerciseEntity getExercise() { return exercise; }
    public LocalDate getChallengeDate() { return challengeDate; }
    public int getGradeNumber() { return gradeNumber; }
    public boolean isCompleted() { return completed; }
    public int getAttempts() { return attempts; }
}
