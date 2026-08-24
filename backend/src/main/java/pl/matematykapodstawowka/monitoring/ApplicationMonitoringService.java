package pl.matematykapodstawowka.monitoring;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ApplicationMonitoringService {

    private static final Logger SECURITY_AUDIT = LoggerFactory.getLogger("security.audit");

    private final MeterRegistry meterRegistry;

    public ApplicationMonitoringService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void mailDelivered(MailMessageType messageType) {
        mailCounter(messageType, "success").increment();
        SECURITY_AUDIT.info("event=mail_delivery outcome=success message_type={}", messageType.metricValue());
    }

    public void mailFailed(MailMessageType messageType, Class<?> errorType) {
        mailCounter(messageType, "failure").increment();
        SECURITY_AUDIT.error(
                "event=mail_delivery outcome=failure message_type={} error_type={}",
                messageType.metricValue(),
                safeErrorType(errorType)
        );
    }

    public void mailSkipped(MailMessageType messageType) {
        mailCounter(messageType, "skipped").increment();
        SECURITY_AUDIT.warn("event=mail_delivery outcome=skipped message_type={} reason=smtp_disabled", messageType.metricValue());
    }

    public void passwordResetDispatchFailed(Class<?> errorType) {
        Counter.builder("matmastart.security.dispatch")
                .description("Błędy asynchronicznego przetwarzania operacji bezpieczeństwa")
                .tag("flow", "password_reset")
                .tag("outcome", "failure")
                .register(meterRegistry)
                .increment();
        SECURITY_AUDIT.error(
                "event=security_dispatch outcome=failure flow=password_reset error_type={}",
                safeErrorType(errorType)
        );
    }

    public void authenticationSucceeded() {
        authenticationCounter("success", "password").increment();
        SECURITY_AUDIT.info("event=authentication outcome=success method=password");
    }

    public void adminChallengeIssued() {
        authenticationCounter("challenge_issued", "password").increment();
        SECURITY_AUDIT.info("event=authentication outcome=challenge_issued method=password");
    }

    public void adminCodeSucceeded() {
        authenticationCounter("success", "admin_code").increment();
        SECURITY_AUDIT.info("event=authentication outcome=success method=admin_code");
    }

    public void authenticationFailed(boolean blocked) {
        String outcome = blocked ? "blocked" : "failure";
        authenticationCounter(outcome, "password").increment();
        SECURITY_AUDIT.warn("event=authentication outcome={} method=password", outcome);
    }

    public void adminCodeFailed(boolean blocked) {
        String outcome = blocked ? "blocked" : "failure";
        authenticationCounter(outcome, "admin_code").increment();
        SECURITY_AUDIT.warn("event=authentication outcome={} method=admin_code", outcome);
    }

    public void adminSessionsExpired(int count) {
        if (count <= 0) return;
        Counter.builder("matmastart.admin.sessions.expired")
                .description("Liczba sesji administratora wygaszonych przez limit równoczesnych sesji")
                .register(meterRegistry)
                .increment(count);
        SECURITY_AUDIT.info("event=admin_session_limit outcome=expired expired_sessions={}", count);
    }

    public void securityDataCleaned(
            int securityTokens,
            int loginAttemptCounters,
            int requestLimitCounters,
            int unverifiedAccounts
    ) {
        cleanupCounter("security_tokens", securityTokens);
        cleanupCounter("login_attempt_counters", loginAttemptCounters);
        cleanupCounter("request_limit_counters", requestLimitCounters);
        cleanupCounter("unverified_accounts", unverifiedAccounts);

        if (securityTokens + loginAttemptCounters + requestLimitCounters + unverifiedAccounts <= 0) return;
        SECURITY_AUDIT.info(
                "event=security_data_cleanup outcome=success security_tokens={} login_attempt_counters={} request_limit_counters={} unverified_accounts={}",
                securityTokens,
                loginAttemptCounters,
                requestLimitCounters,
                unverifiedAccounts
        );
    }

    private Counter mailCounter(MailMessageType messageType, String outcome) {
        return Counter.builder("matmastart.mail.delivery")
                .description("Wyniki prób wysłania wiadomości bezpieczeństwa")
                .tag("message_type", messageType.metricValue())
                .tag("outcome", outcome)
                .register(meterRegistry);
    }

    private Counter authenticationCounter(String outcome, String method) {
        return Counter.builder("matmastart.authentication.attempts")
                .description("Wyniki prób uwierzytelnienia")
                .tag("method", method)
                .tag("outcome", outcome)
                .register(meterRegistry);
    }

    private void cleanupCounter(String dataType, int count) {
        if (count <= 0) return;
        Counter.builder("matmastart.security.cleanup.deleted")
                .description("Liczba rekordów technicznych usuniętych przez automatyczne sprzątanie")
                .tag("data_type", dataType)
                .register(meterRegistry)
                .increment(count);
    }

    private static String safeErrorType(Class<?> errorType) {
        if (errorType == null || errorType.getSimpleName().isBlank()) return "UnknownMailError";
        return errorType.getSimpleName().replaceAll("[^A-Za-z0-9_$]", "_");
    }
}
