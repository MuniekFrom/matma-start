package pl.matematykapodstawowka.account.security;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.account.persistence.UserRole;
import pl.matematykapodstawowka.account.security.persistence.AccountSecurityTokenEntity;
import pl.matematykapodstawowka.account.security.persistence.AccountSecurityTokenRepository;
import pl.matematykapodstawowka.account.security.persistence.LoginAttemptLimitEntity;
import pl.matematykapodstawowka.account.security.persistence.LoginAttemptLimitRepository;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitEntity;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitRepository;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class SecurityDataCleanupIntegrationTest {

    @Autowired private SecurityDataCleanup cleanup;
    @Autowired private UserAccountRepository userRepository;
    @Autowired private AccountSecurityTokenRepository tokenRepository;
    @Autowired private LoginAttemptLimitRepository loginAttemptRepository;
    @Autowired private RequestRateLimitRepository requestRateLimitRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;

    @Test
    void deletesOnlyStaleTechnicalDataAndOldUnverifiedNonAdminAccounts() {
        Instant now = Instant.parse("2026-08-20T08:00:00Z");
        UserAccountEntity oldUnverified = userRepository.save(user("cleanup-old@example.test", "cleanup_old"));
        UserAccountEntity recentUnverified = userRepository.save(user("cleanup-recent@example.test", "cleanup_recent"));
        UserAccountEntity oldAdmin = user("cleanup-admin@example.test", "cleanup_admin");
        oldAdmin.updateAdministration(UserRole.ADMIN, null, true);
        oldAdmin = userRepository.save(oldAdmin);

        tokenRepository.save(new AccountSecurityTokenEntity(
                UUID.randomUUID().toString(),
                recentUnverified,
                SecurityTokenType.PASSWORD_RESET,
                "a".repeat(64),
                now.minusSeconds(1)
        ));
        AccountSecurityTokenEntity consumedAdminCode = new AccountSecurityTokenEntity(
                UUID.randomUUID().toString(),
                oldAdmin,
                SecurityTokenType.ADMIN_LOGIN_CODE,
                "b".repeat(64),
                now.plus(Duration.ofMinutes(10))
        );
        consumedAdminCode.consume();
        tokenRepository.save(consumedAdminCode);
        AccountSecurityTokenEntity activeVerification = tokenRepository.save(new AccountSecurityTokenEntity(
                UUID.randomUUID().toString(),
                recentUnverified,
                SecurityTokenType.EMAIL_VERIFICATION,
                "c".repeat(64),
                now.plus(Duration.ofDays(1))
        ));

        String loginCounterId = "d".repeat(64);
        loginAttemptRepository.save(new LoginAttemptLimitEntity(loginCounterId, now));
        String requestCounterId = "e".repeat(64);
        requestRateLimitRepository.save(new RequestRateLimitEntity(requestCounterId, "PASSWORD_RESET", "IP", now));

        entityManager.flush();
        jdbcTemplate.update(
                "UPDATE app_users SET created_at = ? WHERE id IN (?, ?)",
                Timestamp.from(now.minus(Duration.ofDays(31))),
                oldUnverified.getId(),
                oldAdmin.getId()
        );
        jdbcTemplate.update(
                "UPDATE login_attempt_limits SET updated_at = ? WHERE identifier_hash = ?",
                Timestamp.from(now.minus(Duration.ofHours(25))),
                loginCounterId
        );
        jdbcTemplate.update(
                "UPDATE request_rate_limits SET updated_at = ? WHERE limit_key_hash = ?",
                Timestamp.from(now.minus(Duration.ofHours(25))),
                requestCounterId
        );
        entityManager.clear();

        SecurityDataCleanup.CleanupSummary summary = cleanup.removeStaleDataAt(now);
        entityManager.flush();
        entityManager.clear();

        assertEquals(new SecurityDataCleanup.CleanupSummary(2, 1, 1, 1), summary);
        assertFalse(userRepository.existsById(oldUnverified.getId()));
        assertTrue(userRepository.existsById(recentUnverified.getId()));
        assertTrue(userRepository.existsById(oldAdmin.getId()));
        assertFalse(tokenRepository.findByTokenHashAndTokenType("a".repeat(64), SecurityTokenType.PASSWORD_RESET).isPresent());
        assertFalse(tokenRepository.findByTokenHashAndTokenType("b".repeat(64), SecurityTokenType.ADMIN_LOGIN_CODE).isPresent());
        assertTrue(tokenRepository.findByTokenHashAndTokenType("c".repeat(64), SecurityTokenType.EMAIL_VERIFICATION).isPresent());
        assertFalse(loginAttemptRepository.existsById(loginCounterId));
        assertFalse(requestRateLimitRepository.existsById(requestCounterId));
    }

    private UserAccountEntity user(String email, String nickname) {
        return new UserAccountEntity(email, nickname, "{noop}test-password", 5);
    }

}
