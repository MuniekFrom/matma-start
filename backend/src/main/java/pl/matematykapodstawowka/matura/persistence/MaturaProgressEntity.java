package pl.matematykapodstawowka.matura.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;

import java.time.Instant;

@Entity
@Table(name = "matura_training_progress",
        uniqueConstraints = @UniqueConstraint(name = "uq_matura_training_progress_user", columnNames = "user_id"))
public class MaturaProgressEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccountEntity user;

    @Column(name = "state_json", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String stateJson;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MaturaProgressEntity() {}

    public MaturaProgressEntity(UserAccountEntity user, String stateJson) {
        this.user = user;
        update(stateJson);
    }

    public void update(String stateJson) {
        this.stateJson = stateJson;
        this.updatedAt = Instant.now();
    }

    public String getStateJson() { return stateJson; }
    public Instant getUpdatedAt() { return updatedAt; }
}
