package pl.matematykapodstawowka.diagnostic.persistence;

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
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;

import java.time.Instant;

@Entity
@Table(name = "diagnostic_sessions")
public class DiagnosticSessionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @Column(name = "grade_number", nullable = false)
    private Integer gradeNumber;

    @Column(name = "requested_question_count", nullable = false)
    private Integer requestedQuestionCount;

    @Column(name = "answered_question_count", nullable = false)
    private Integer answeredQuestionCount;

    @Column(name = "correct_answers", nullable = false)
    private Integer correctAnswers;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DiagnosticStatus status;

    @Column(length = 2000)
    private String summary;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected DiagnosticSessionEntity() {
    }

    public DiagnosticSessionEntity(UserAccountEntity user, int gradeNumber, int requestedQuestionCount) {
        this.user = user;
        this.gradeNumber = gradeNumber;
        this.requestedQuestionCount = requestedQuestionCount;
        this.answeredQuestionCount = 0;
        this.correctAnswers = 0;
        this.status = DiagnosticStatus.IN_PROGRESS;
        this.startedAt = Instant.now();
    }

    public void complete(int answeredQuestionCount, int correctAnswers, String summary) {
        this.answeredQuestionCount = answeredQuestionCount;
        this.correctAnswers = correctAnswers;
        this.summary = summary;
        this.status = DiagnosticStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return user.getId(); }
    public Integer getGradeNumber() { return gradeNumber; }
    public Integer getRequestedQuestionCount() { return requestedQuestionCount; }
    public Integer getAnsweredQuestionCount() { return answeredQuestionCount; }
    public Integer getCorrectAnswers() { return correctAnswers; }
    public DiagnosticStatus getStatus() { return status; }
    public String getSummary() { return summary; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
}
