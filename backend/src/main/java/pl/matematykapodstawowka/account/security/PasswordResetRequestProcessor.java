package pl.matematykapodstawowka.account.security;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import pl.matematykapodstawowka.monitoring.ApplicationMonitoringService;

@Service
public class PasswordResetRequestProcessor {

    private final PasswordResetTokenService tokenService;
    private final AccountSecurityMailService mailService;
    private final ApplicationMonitoringService monitoring;

    public PasswordResetRequestProcessor(
            PasswordResetTokenService tokenService,
            AccountSecurityMailService mailService,
            ApplicationMonitoringService monitoring
    ) {
        this.tokenService = tokenService;
        this.mailService = mailService;
        this.monitoring = monitoring;
    }

    @Async("passwordResetExecutor")
    public void enqueue(String rawEmail) {
        try {
            tokenService.issueForEmail(rawEmail).forEach(delivery ->
                    mailService.sendPasswordReset(delivery.user(), delivery.token()));
        } catch (RuntimeException exception) {
            monitoring.passwordResetDispatchFailed(exception.getClass());
        }
    }
}
