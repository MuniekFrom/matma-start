package pl.matematykapodstawowka.mathhelp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "math_help_requests")
public class MathHelpRequestEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(nullable = false, length = 1000) private String question;
    @Column(nullable = false, length = 40) private String topic;
    @Column(name = "response_title", nullable = false, length = 255) private String responseTitle;
    @Column(name = "steps_text", nullable = false, columnDefinition = "TEXT") private String stepsText;
    @Column(nullable = false, length = 500) private String answer;
    @Column(name = "similar_question", nullable = false, length = 1000) private String similarQuestion;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "deleted_at") private Instant deletedAt;
    protected MathHelpRequestEntity() {}
    public MathHelpRequestEntity(Long userId, String question, String topic, String responseTitle, List<String> steps, String answer, String similarQuestion, Instant createdAt) {
        this.userId = userId; this.question = question; this.topic = topic; this.responseTitle = responseTitle;
        this.stepsText = String.join("\n", steps); this.answer = answer; this.similarQuestion = similarQuestion; this.createdAt = createdAt;
    }
    public Long getId() { return id; }
    public String getQuestion() { return question; }
    public String getTopic() { return topic; }
    public String getResponseTitle() { return responseTitle; }
    public List<String> getSteps() { return List.of(stepsText.split("\\n", -1)); }
    public String getAnswer() { return answer; }
    public String getSimilarQuestion() { return similarQuestion; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDeletedAt() { return deletedAt; }
    public void hideFromHistory(Instant deletedAt) {
        this.question = "[usunięto]";
        this.responseTitle = "Usunięte rozwiązanie";
        this.stepsText = "[usunięto]";
        this.answer = "[usunięto]";
        this.similarQuestion = "[usunięto]";
        this.deletedAt = deletedAt;
    }
}
