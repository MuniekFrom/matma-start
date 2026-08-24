package pl.matematykapodstawowka.points.persistence;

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
import pl.matematykapodstawowka.points.PointEventType;

import java.time.Instant;

@Entity
@Table(
        name = "point_events",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_point_event_user_type_key",
                columnNames = {"user_id", "event_type", "event_key"}
        )
)
public class PointEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40)
    private PointEventType eventType;

    @Column(name = "event_key", nullable = false, length = 180)
    private String eventKey;

    @Column(nullable = false)
    private Integer points;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(nullable = false, length = 400)
    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PointEventEntity() {
    }

    public PointEventEntity(
            UserAccountEntity user,
            PointEventType eventType,
            String eventKey,
            int points,
            String title,
            String description
    ) {
        this.user = user;
        this.eventType = eventType;
        this.eventKey = eventKey;
        this.points = points;
        this.title = title;
        this.description = description;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public PointEventType getEventType() { return eventType; }
    public String getEventKey() { return eventKey; }
    public Integer getPoints() { return points; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
}

