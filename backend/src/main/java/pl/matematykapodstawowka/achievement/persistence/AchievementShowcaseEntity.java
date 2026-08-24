package pl.matematykapodstawowka.achievement.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;

import java.time.Instant;

@Entity
@Table(
        name = "achievement_showcase",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_achievement_showcase_user_medal", columnNames = {"user_id", "achievement_id"}),
                @UniqueConstraint(name = "uq_achievement_showcase_user_position", columnNames = {"user_id", "display_order"})
        }
)
public class AchievementShowcaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @Column(name = "achievement_id", nullable = false, length = 60)
    private String achievementId;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder;

    @Column(name = "selected_at", nullable = false)
    private Instant selectedAt;

    protected AchievementShowcaseEntity() {
    }

    public AchievementShowcaseEntity(UserAccountEntity user, String achievementId, int displayOrder) {
        this.user = user;
        this.achievementId = achievementId;
        this.displayOrder = displayOrder;
        this.selectedAt = Instant.now();
    }

    public String getAchievementId() {
        return achievementId;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }
}
