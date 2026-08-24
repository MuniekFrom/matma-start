package pl.matematykapodstawowka.dailyplan.persistence;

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
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "daily_plan_items",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_daily_plan_user_date_order", columnNames = {"user_id", "plan_date", "item_order"}),
                @UniqueConstraint(name = "uq_daily_plan_user_date_exercise", columnNames = {"user_id", "plan_date", "exercise_id"})
        }
)
public class DailyPlanItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private ExerciseEntity exercise;

    @Column(name = "plan_date", nullable = false)
    private LocalDate planDate;

    @Column(name = "item_order", nullable = false)
    private Integer itemOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DailyPlanSource source;

    @Column(nullable = false, length = 300)
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected DailyPlanItemEntity() {
    }

    public DailyPlanItemEntity(UserAccountEntity user, ExerciseEntity exercise, LocalDate planDate, int itemOrder, DailyPlanSource source, String reason) {
        this.user = user;
        this.exercise = exercise;
        this.planDate = planDate;
        this.itemOrder = itemOrder;
        this.source = source;
        this.reason = reason;
        this.createdAt = Instant.now();
    }

    public ExerciseEntity getExercise() { return exercise; }
    public Integer getItemOrder() { return itemOrder; }
    public DailyPlanSource getSource() { return source; }
    public String getReason() { return reason; }
}
