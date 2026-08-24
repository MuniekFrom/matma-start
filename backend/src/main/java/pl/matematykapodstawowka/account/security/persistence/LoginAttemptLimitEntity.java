package pl.matematykapodstawowka.account.security.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "login_attempt_limits")
public class LoginAttemptLimitEntity {

    private static final Duration ATTEMPT_WINDOW = Duration.ofMinutes(15);
    private static final Duration BLOCK_DURATION = Duration.ofMinutes(15);
    private static final int MAX_FAILURES = 5;

    @Id
    @Column(name = "identifier_hash", length = 64)
    private String identifierHash;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    @Column(name = "first_failed_at", nullable = false)
    private Instant firstFailedAt;

    @Column(name = "blocked_until")
    private Instant blockedUntil;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LoginAttemptLimitEntity() {
    }

    public LoginAttemptLimitEntity(String identifierHash, Instant now) {
        this.identifierHash = identifierHash;
        this.failedAttempts = 0;
        this.firstFailedAt = now;
        this.updatedAt = now;
    }

    public boolean isBlocked(Instant now) {
        return blockedUntil != null && blockedUntil.isAfter(now);
    }

    public void recordFailure(Instant now) {
        if (now.isAfter(firstFailedAt.plus(ATTEMPT_WINDOW)) || (blockedUntil != null && !blockedUntil.isAfter(now))) {
            failedAttempts = 0;
            firstFailedAt = now;
            blockedUntil = null;
        }
        failedAttempts++;
        updatedAt = now;
        if (failedAttempts >= MAX_FAILURES) blockedUntil = now.plus(BLOCK_DURATION);
    }
}
