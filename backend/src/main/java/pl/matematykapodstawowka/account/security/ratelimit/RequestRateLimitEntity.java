package pl.matematykapodstawowka.account.security.ratelimit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "request_rate_limits")
public class RequestRateLimitEntity {

    @Id
    @Column(name = "limit_key_hash", length = 64)
    private String limitKeyHash;

    @Column(name = "action_name", nullable = false, length = 40)
    private String actionName;

    @Column(name = "scope_name", nullable = false, length = 20)
    private String scopeName;

    @Column(name = "request_count", nullable = false)
    private int requestCount;

    @Column(name = "window_started_at", nullable = false)
    private Instant windowStartedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RequestRateLimitEntity() {
    }

    public RequestRateLimitEntity(String limitKeyHash, String actionName, String scopeName, Instant now) {
        this.limitKeyHash = limitKeyHash;
        this.actionName = actionName;
        this.scopeName = scopeName;
        this.windowStartedAt = now;
        this.updatedAt = now;
    }

    public boolean consume(Instant now, int maximumRequests, Duration window) {
        if (!now.isBefore(windowStartedAt.plus(window))) {
            requestCount = 0;
            windowStartedAt = now;
        }
        updatedAt = now;
        if (requestCount >= maximumRequests) return false;
        requestCount++;
        return true;
    }

    public long retryAfterSeconds(Instant now, Duration window) {
        return Math.max(1, Duration.between(now, windowStartedAt.plus(window)).toSeconds());
    }
}
