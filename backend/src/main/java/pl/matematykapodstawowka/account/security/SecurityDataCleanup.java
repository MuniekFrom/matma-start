package pl.matematykapodstawowka.account.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.account.persistence.UserRole;
import pl.matematykapodstawowka.account.security.persistence.AccountSecurityTokenRepository;
import pl.matematykapodstawowka.account.security.persistence.LoginAttemptLimitRepository;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitRepository;
import pl.matematykapodstawowka.monitoring.ApplicationMonitoringService;

import java.time.Duration;
import java.time.Instant;

@Component
class SecurityDataCleanup {

    private final AccountSecurityTokenRepository tokenRepository;
    private final LoginAttemptLimitRepository loginAttemptRepository;
    private final RequestRateLimitRepository requestRateLimitRepository;
    private final UserAccountRepository userRepository;
    private final ApplicationMonitoringService monitoring;
    private final Duration loginAttemptRetention;
    private final Duration requestLimitRetention;
    private final Duration unverifiedAccountRetention;

    SecurityDataCleanup(
            AccountSecurityTokenRepository tokenRepository,
            LoginAttemptLimitRepository loginAttemptRepository,
            RequestRateLimitRepository requestRateLimitRepository,
            UserAccountRepository userRepository,
            ApplicationMonitoringService monitoring,
            @Value("${app.security.login-attempt-retention:24h}") Duration loginAttemptRetention,
            @Value("${app.security.request-limit-retention:24h}") Duration requestLimitRetention,
            @Value("${app.security.unverified-account-retention:30d}") Duration unverifiedAccountRetention
    ) {
        this.tokenRepository = tokenRepository;
        this.loginAttemptRepository = loginAttemptRepository;
        this.requestRateLimitRepository = requestRateLimitRepository;
        this.userRepository = userRepository;
        this.monitoring = monitoring;
        this.loginAttemptRetention = requirePositive(loginAttemptRetention, "app.security.login-attempt-retention");
        this.requestLimitRetention = requirePositive(requestLimitRetention, "app.security.request-limit-retention");
        this.unverifiedAccountRetention = requirePositive(unverifiedAccountRetention, "app.security.unverified-account-retention");
    }

    @Scheduled(
            fixedDelayString = "${app.security.cleanup-delay:1h}",
            initialDelayString = "${app.security.cleanup-initial-delay:5m}"
    )
    @Transactional
    public void removeStaleData() {
        removeStaleDataAt(Instant.now());
    }

    CleanupSummary removeStaleDataAt(Instant now) {
        int securityTokens = tokenRepository.deleteUnusable(now);
        int loginAttemptCounters = loginAttemptRepository.deleteOlderThan(now.minus(loginAttemptRetention));
        int requestLimitCounters = requestRateLimitRepository.deleteOlderThan(now.minus(requestLimitRetention));
        int unverifiedAccounts = userRepository.deleteUnverifiedCreatedBefore(
                now.minus(unverifiedAccountRetention),
                UserRole.ADMIN
        );

        CleanupSummary summary = new CleanupSummary(
                securityTokens,
                loginAttemptCounters,
                requestLimitCounters,
                unverifiedAccounts
        );
        monitoring.securityDataCleaned(
                summary.securityTokens(),
                summary.loginAttemptCounters(),
                summary.requestLimitCounters(),
                summary.unverifiedAccounts()
        );
        return summary;
    }

    private static Duration requirePositive(Duration duration, String propertyName) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(propertyName + " musi być dodatnim okresem czasu.");
        }
        return duration;
    }

    record CleanupSummary(
            int securityTokens,
            int loginAttemptCounters,
            int requestLimitCounters,
            int unverifiedAccounts
    ) {
    }
}
