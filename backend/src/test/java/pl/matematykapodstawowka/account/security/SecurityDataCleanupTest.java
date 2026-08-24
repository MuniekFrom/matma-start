package pl.matematykapodstawowka.account.security;

import org.junit.jupiter.api.Test;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.account.persistence.UserRole;
import pl.matematykapodstawowka.account.security.persistence.AccountSecurityTokenRepository;
import pl.matematykapodstawowka.account.security.persistence.LoginAttemptLimitRepository;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitRepository;
import pl.matematykapodstawowka.monitoring.ApplicationMonitoringService;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SecurityDataCleanupTest {

    private final AccountSecurityTokenRepository tokenRepository = mock(AccountSecurityTokenRepository.class);
    private final LoginAttemptLimitRepository loginAttemptRepository = mock(LoginAttemptLimitRepository.class);
    private final RequestRateLimitRepository requestRateLimitRepository = mock(RequestRateLimitRepository.class);
    private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
    private final ApplicationMonitoringService monitoring = mock(ApplicationMonitoringService.class);

    @Test
    void removesUnusableTokensInactiveCountersAndOldUnverifiedAccounts() {
        Instant now = Instant.parse("2026-08-20T08:00:00Z");
        when(tokenRepository.deleteUnusable(now)).thenReturn(4);
        when(loginAttemptRepository.deleteOlderThan(now.minus(Duration.ofHours(24)))).thenReturn(2);
        when(requestRateLimitRepository.deleteOlderThan(now.minus(Duration.ofHours(24)))).thenReturn(3);
        when(userRepository.deleteUnverifiedCreatedBefore(now.minus(Duration.ofDays(30)), UserRole.ADMIN)).thenReturn(1);

        SecurityDataCleanup cleanup = cleanup(Duration.ofHours(24), Duration.ofHours(24), Duration.ofDays(30));
        SecurityDataCleanup.CleanupSummary summary = cleanup.removeStaleDataAt(now);

        assertEquals(new SecurityDataCleanup.CleanupSummary(4, 2, 3, 1), summary);
        verify(tokenRepository).deleteUnusable(now);
        verify(loginAttemptRepository).deleteOlderThan(now.minus(Duration.ofHours(24)));
        verify(requestRateLimitRepository).deleteOlderThan(now.minus(Duration.ofHours(24)));
        verify(userRepository).deleteUnverifiedCreatedBefore(now.minus(Duration.ofDays(30)), UserRole.ADMIN);
        verify(monitoring).securityDataCleaned(4, 2, 3, 1);
    }

    @Test
    void rejectsNonPositiveRetentionPeriods() {
        assertThrows(
                IllegalArgumentException.class,
                () -> cleanup(Duration.ZERO, Duration.ofHours(24), Duration.ofDays(30))
        );
    }

    private SecurityDataCleanup cleanup(
            Duration loginRetention,
            Duration requestRetention,
            Duration accountRetention
    ) {
        return new SecurityDataCleanup(
                tokenRepository,
                loginAttemptRepository,
                requestRateLimitRepository,
                userRepository,
                monitoring,
                loginRetention,
                requestRetention,
                accountRetention
        );
    }
}
