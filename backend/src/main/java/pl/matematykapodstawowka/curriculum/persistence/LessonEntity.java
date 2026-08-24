package pl.matematykapodstawowka.curriculum.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "lessons")
public class LessonEntity {

    @Id
    @Column(nullable = false, length = 100)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id", nullable = false)
    private TopicEntity topic;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, length = 3000)
    private String introduction;

    @ElementCollection
    @CollectionTable(name = "lesson_steps", joinColumns = @JoinColumn(name = "lesson_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "content", nullable = false, length = 3000)
    private List<String> steps = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "lesson_examples", joinColumns = @JoinColumn(name = "lesson_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "content", nullable = false, length = 3000)
    private List<String> examples = new ArrayList<>();

    @Column(name = "admin_managed", nullable = false)
    private boolean adminManaged;

    protected LessonEntity() {
    }

    public LessonEntity(
            String id,
            TopicEntity topic,
            Integer sortOrder,
            String title,
            String introduction,
            List<String> steps,
            List<String> examples
    ) {
        this.id = id;
        this.topic = topic;
        this.sortOrder = sortOrder;
        this.title = title;
        this.introduction = introduction;
        this.steps = new ArrayList<>(steps);
        this.examples = new ArrayList<>(examples);
        this.adminManaged = false;
    }

    public String getId() {
        return id;
    }

    public String getTopicId() {
        return topic.getId();
    }

    public int getGradeNumber() {
        return topic.getGradeNumber();
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public String getTitle() {
        return title;
    }

    public String getIntroduction() {
        return introduction;
    }

    public List<String> getSteps() {
        return List.copyOf(steps);
    }

    public List<String> getExamples() {
        return List.copyOf(examples);
    }

    public TopicEntity getTopic() {
        return topic;
    }

    public void updateContent(String title, String introduction, List<String> steps, List<String> examples) {
        this.title = title;
        this.introduction = introduction;
        this.steps.clear();
        this.steps.addAll(steps);
        this.examples.clear();
        this.examples.addAll(examples);
        this.adminManaged = true;
    }

    public boolean isAdminManaged() { return adminManaged; }
}
