package pl.matematykapodstawowka.curriculum.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "topics")
public class TopicEntity {

    @Id
    @Column(nullable = false, length = 80)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grade_number", nullable = false)
    private GradeEntity grade;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    protected TopicEntity() {
    }

    public TopicEntity(String id, GradeEntity grade, Integer sortOrder, String title, String description) {
        this.id = id;
        this.grade = grade;
        this.sortOrder = sortOrder;
        this.title = title;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public Integer getGradeNumber() {
        return grade.getNumber();
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }
}
