package pl.matematykapodstawowka.account;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.common.error.InvalidCurrentPasswordException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AccountPrivacyService {

    public static final String DELETE_CONFIRMATION = "USUŃ KONTO";

    private final AccountService accountService;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    public AccountPrivacyService(AccountService accountService, PasswordEncoder passwordEncoder, JdbcTemplate jdbcTemplate) {
        this.accountService = accountService;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> exportData(Authentication authentication) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        long userId = user.getId();
        Map<String, Object> export = new LinkedHashMap<>();
        export.put("exportedAt", Instant.now());
        export.put("service", "Matma Start");
        export.put("account", Map.ofEntries(
                Map.entry("id", userId),
                Map.entry("email", nullable(user.getEmail())),
                Map.entry("guardianEmail", nullable(user.getGuardianEmail())),
                Map.entry("nickname", user.getNickname()),
                Map.entry("gradeNumber", user.getGradeNumber() == null ? "" : user.getGradeNumber()),
                Map.entry("role", user.getRole().name()),
                Map.entry("emailVerified", user.isEmailVerified()),
                Map.entry("createdAt", user.getCreatedAt()),
                Map.entry("updatedAt", user.getUpdatedAt()),
                Map.entry("publicProfileEnabled", user.isPublicProfileEnabled())
        ));
        export.put("privacy", Map.ofEntries(
                Map.entry("termsAcceptedAt", nullable(user.getTermsAcceptedAt())),
                Map.entry("termsVersion", nullable(user.getTermsVersion())),
                Map.entry("privacyNoticeAcknowledgedAt", nullable(user.getPrivacyNoticeAcknowledgedAt())),
                Map.entry("privacyNoticeVersion", nullable(user.getPrivacyNoticeVersion()))
        ));
        export.put("parentalConsent", Map.ofEntries(
                Map.entry("required", user.isRequiresParentalConsent()),
                Map.entry("status", user.getParentalConsentStatus().name()),
                Map.entry("confirmedAt", nullable(user.getParentalConsentAt())),
                Map.entry("version", nullable(user.getParentalConsentVersion()))
        ));
        export.put("exerciseAttempts", rows("SELECT * FROM exercise_attempts WHERE user_id = ? ORDER BY created_at", userId));
        export.put("lessonProgress", rows("SELECT * FROM lesson_progress WHERE user_id = ? ORDER BY updated_at", userId));
        export.put("topicResults", rows("SELECT * FROM topic_results WHERE user_id = ? ORDER BY updated_at", userId));
        export.put("dailyLearningActivity", rows("SELECT * FROM daily_learning_activity WHERE user_id = ? ORDER BY activity_date", userId));
        export.put("learningResume", rows("SELECT * FROM learning_resume WHERE user_id = ?", userId));
        export.put("diagnosticSessions", rows("SELECT * FROM diagnostic_sessions WHERE user_id = ? ORDER BY started_at", userId));
        export.put("diagnosticItems", rows("SELECT di.* FROM diagnostic_items di JOIN diagnostic_sessions ds ON ds.id = di.session_id WHERE ds.user_id = ? ORDER BY di.session_id, di.question_order", userId));
        export.put("mistakeNotebook", rows("SELECT * FROM mistake_notebook_entries WHERE user_id = ? ORDER BY last_mistake_at", userId));
        export.put("dailyChallenges", rows("SELECT * FROM daily_challenges WHERE user_id = ? ORDER BY challenge_date", userId));
        export.put("dailyPlan", rows("SELECT * FROM daily_plan_items WHERE user_id = ? ORDER BY plan_date, item_order", userId));
        export.put("spacedRepetition", rows("SELECT * FROM spaced_repetition_states WHERE user_id = ? ORDER BY next_review_on", userId));
        export.put("achievementShowcase", rows("SELECT * FROM achievement_showcase WHERE user_id = ? ORDER BY selected_at", userId));
        export.put("pointEvents", rows("SELECT * FROM point_events WHERE user_id = ? ORDER BY created_at", userId));
        export.put("maturaTraining", rows("SELECT * FROM matura_training_progress WHERE user_id = ?", userId));
        return export;
    }

    @Transactional
    public void deleteAccount(Authentication authentication, AccountDeletionRequest request) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }
        if (!DELETE_CONFIRMATION.equals(request.confirmation())) {
            throw new IllegalArgumentException("Wpisz dokładnie: " + DELETE_CONFIRMATION);
        }
        long userId = user.getId();
        jdbcTemplate.update("DELETE FROM diagnostic_items WHERE session_id IN (SELECT id FROM diagnostic_sessions WHERE user_id = ?)", userId);
        for (String table : List.of(
                "account_security_tokens", "point_events", "achievement_showcase", "matura_training_progress", "spaced_repetition_states",
                "daily_challenges", "daily_plan_items", "mistake_notebook_entries", "diagnostic_sessions", "learning_resume",
                "daily_learning_activity", "topic_results", "lesson_progress", "exercise_attempts"
        )) {
            jdbcTemplate.update("DELETE FROM " + table + " WHERE user_id = ?", userId);
        }
        jdbcTemplate.update("DELETE FROM app_users WHERE id = ?", userId);
    }

    private List<Map<String, Object>> rows(String sql, long userId) {
        return jdbcTemplate.queryForList(sql, userId);
    }

    private Object nullable(Object value) {
        return value == null ? "" : value;
    }
}
