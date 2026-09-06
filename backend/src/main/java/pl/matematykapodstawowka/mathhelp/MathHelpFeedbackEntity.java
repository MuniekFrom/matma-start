package pl.matematykapodstawowka.mathhelp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "math_help_feedback")
public class MathHelpFeedbackEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false)
    private Long requestId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "feedback_type", nullable = false, length = 40)
    private MathHelpFeedbackType type;

    @Column(nullable = false, length = 1000)
    private String question;

    @Column(name = "given_answer", nullable = false, length = 500)
    private String givenAnswer;

    @Column(length = 500)
    private String comment;

    @Column(name = "reported_at", nullable = false)
    private Instant reportedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MathHelpFeedbackEntity() {}

    public MathHelpFeedbackEntity(
            Long requestId,
            Long userId,
            MathHelpFeedbackType type,
            String question,
            String givenAnswer,
            String comment,
            Instant now
    ) {
        this.requestId = requestId;
        this.userId = userId;
        this.type = type;
        this.question = question;
        this.givenAnswer = givenAnswer;
        this.comment = comment;
        this.reportedAt = now;
        this.updatedAt = now;
    }

    public void update(MathHelpFeedbackType type, String comment, Instant now) {
        this.type = type;
        this.comment = comment;
        this.updatedAt = now;
    }

    public Long getRequestId() { return requestId; }
    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public MathHelpFeedbackType getType() { return type; }
    public String getQuestion() { return question; }
    public String getGivenAnswer() { return givenAnswer; }
    public String getComment() { return comment; }
    public Instant getReportedAt() { return reportedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
