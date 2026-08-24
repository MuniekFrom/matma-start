package pl.matematykapodstawowka.curriculum.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "school_grades")
public class GradeEntity {

    @Id
    @Column(name = "grade_number", nullable = false)
    private Integer number;

    @Column(nullable = false, length = 50)
    private String name;

    protected GradeEntity() {
    }

    public GradeEntity(Integer number, String name) {
        this.number = number;
        this.name = name;
    }

    public Integer getNumber() {
        return number;
    }

    public String getName() {
        return name;
    }
}
