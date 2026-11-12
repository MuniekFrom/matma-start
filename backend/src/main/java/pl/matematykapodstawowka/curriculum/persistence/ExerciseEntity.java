package pl.matematykapodstawowka.curriculum.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "exercises")
public class ExerciseEntity {

    @Id
    @Column(nullable = false, length = 100)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id", nullable = false)
    private TopicEntity topic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id")
    private LessonEntity lesson;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "exercise_type", nullable = false, length = 20)
    private ExerciseType exerciseType;

    @Column(nullable = false, length = 500)
    private String instruction;

    @Column(nullable = false, length = 2000)
    private String question;

    @Column(nullable = false, length = 30)
    private String difficulty;

    @Column(nullable = false, length = 2000)
    private String hint;

    @ElementCollection
    @CollectionTable(name = "exercise_accepted_answers", joinColumns = @JoinColumn(name = "exercise_id"))
    @Column(name = "answer", nullable = false, length = 255)
    private Set<String> acceptedAnswers = new LinkedHashSet<>();

    @Column(nullable = false, length = 3000)
    private String explanation;

    @Column(name = "admin_managed", nullable = false)
    private boolean adminManaged;

    @Enumerated(EnumType.STRING)
    @Column(name = "quality_status", nullable = false, length = 20)
    private ExerciseQualityStatus qualityStatus;

    @Column(name = "structure_family", length = 120)
    private String structureFamily;

    @Column(name = "reasoning_kind", length = 40)
    private String reasoningKind;

    public String getStructureFamily() { return structureFamily; }
    public String getReasoningKind() { return reasoningKind; }

    public void describeGeneratedStructure(String family, String reasoning) {
        this.structureFamily = family;
        this.reasoningKind = reasoning;
    }

    public boolean refreshGeneratedContent(
            String instruction,
            String question,
            String difficulty,
            String hint,
            Set<String> acceptedAnswers,
            String explanation,
            String family,
            String reasoning
    ) {
        if (adminManaged) return false;
        boolean answersChanged = !Objects.equals(this.acceptedAnswers, acceptedAnswers);
        boolean changed = !Objects.equals(this.instruction, instruction)
                || !Objects.equals(this.question, question)
                || !Objects.equals(this.difficulty, difficulty)
                || !Objects.equals(this.hint, hint)
                || answersChanged
                || !Objects.equals(this.explanation, explanation)
                || !Objects.equals(this.structureFamily, family)
                || !Objects.equals(this.reasoningKind, reasoning)
                || qualityStatus != ExerciseQualityStatus.PUBLISHED;
        if (!changed) return false;
        this.instruction = instruction;
        this.question = question;
        this.difficulty = difficulty;
        this.hint = hint;
        if (answersChanged) {
            this.acceptedAnswers.clear();
            this.acceptedAnswers.addAll(acceptedAnswers);
        }
        this.explanation = explanation;
        this.structureFamily = family;
        this.reasoningKind = reasoning;
        this.qualityStatus = ExerciseQualityStatus.PUBLISHED;
        return true;
    }

    public void retireLegacyGeneratedExercise() {
        if (!adminManaged && id.startsWith("practice-auto-")) qualityStatus = ExerciseQualityStatus.DRAFT;
    }

    protected ExerciseEntity() {
    }

    public ExerciseEntity(
            String id,
            TopicEntity topic,
            LessonEntity lesson,
            Integer sortOrder,
            ExerciseType exerciseType,
            String instruction,
            String question,
            String difficulty,
            String hint,
            Set<String> acceptedAnswers,
            String explanation
    ) {
        this.id = id;
        this.topic = topic;
        this.lesson = lesson;
        this.sortOrder = sortOrder;
        this.exerciseType = exerciseType;
        this.instruction = instruction;
        this.question = question;
        this.difficulty = difficulty;
        this.hint = hint;
        this.acceptedAnswers = new LinkedHashSet<>(acceptedAnswers);
        this.explanation = explanation;
        this.adminManaged = false;
        this.qualityStatus = ExerciseQualityStatus.PUBLISHED;
    }

    public String getId() {
        return id;
    }

    public String getTopicId() {
        return topic.getId();
    }

    public TopicEntity getTopic() {
        return topic;
    }

    public String getLessonId() {
        return lesson == null ? null : lesson.getId();
    }

    public LessonEntity getLesson() {
        return lesson;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public ExerciseType getExerciseType() {
        return exerciseType;
    }

    public String getInstruction() {
        return instruction;
    }

    public String getQuestion() {
        return question;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void changeDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getHint() {
        return hint;
    }

    public Set<String> getAcceptedAnswers() {
        return Set.copyOf(acceptedAnswers);
    }

    public String getExplanation() {
        return explanation;
    }

    public boolean isAdminManaged() {
        return adminManaged;
    }

    public void updateContent(
            ExerciseType exerciseType,
            String instruction,
            String question,
            String difficulty,
            String hint,
            Set<String> acceptedAnswers,
            String explanation,
            ExerciseQualityStatus qualityStatus
    ) {
        this.exerciseType = exerciseType;
        this.instruction = instruction;
        this.question = question;
        this.difficulty = difficulty;
        this.hint = hint;
        this.acceptedAnswers.clear();
        this.acceptedAnswers.addAll(acceptedAnswers);
        this.explanation = explanation;
        this.adminManaged = true;
        this.structureFamily = null;
        this.reasoningKind = null;
        this.qualityStatus = qualityStatus;
    }

    public ExerciseQualityStatus getQualityStatus() { return qualityStatus; }

    public boolean isPublished() {
        return qualityStatus == ExerciseQualityStatus.PUBLISHED && qualityIssues().isEmpty();
    }

    public java.util.List<String> qualityIssues() {
        java.util.List<String> issues = new java.util.ArrayList<>();
        if (topic == null || topic.getGradeNumber() == null) issues.add("Brak klasy");
        if (topic == null) issues.add("Brak działu");
        if (lesson == null) issues.add("Brak lekcji");
        if (difficulty == null || difficulty.isBlank()) issues.add("Brak poziomu trudności");
        if (acceptedAnswers == null || acceptedAnswers.stream().allMatch(String::isBlank)) issues.add("Brak poprawnej odpowiedzi");
        if (hint == null || hint.isBlank()) issues.add("Brak podpowiedzi");
        if (explanation == null || explanation.isBlank()) issues.add("Brak rozwiązania krok po kroku");
        return java.util.List.copyOf(issues);
    }
}
