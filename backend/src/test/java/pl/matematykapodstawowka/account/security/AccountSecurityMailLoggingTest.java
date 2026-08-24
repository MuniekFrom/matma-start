package pl.matematykapodstawowka.account.security;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.monitoring.ApplicationMonitoringService;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccountSecurityMailLoggingTest {

    private static final String EMAIL = "private-user@example.test";
    private static final String TOKEN = "raw-secret-reset-token-that-must-never-be-logged";

    @Test
    void shouldRedactTokenAndRecipientFromLocalPreviewLogs() {
        ObjectProvider<JavaMailSender> provider = providerWith(null);
        AccountSecurityMailService service = mailService(provider, false, true);
        UserAccountEntity user = new UserAccountEntity(EMAIL, "private_nickname", "hash", 5);

        String logs = captureLogs(() -> service.sendPasswordReset(user, TOKEN));

        assertFalse(logs.contains(TOKEN));
        assertFalse(logs.contains(EMAIL));
        assertFalse(logs.contains("private_nickname"));
        assertTrue(logs.contains("outcome=redacted"));
    }

    @Test
    void shouldNotLogSmtpExceptionMessageOrRecipient() {
        JavaMailSender sender = mock(JavaMailSender.class);
        doThrow(new MailSendException("SMTP rejected " + EMAIL + " token=" + TOKEN))
                .when(sender).send(any(SimpleMailMessage.class));
        AccountSecurityMailService service = mailService(providerWith(sender), true, false);
        UserAccountEntity user = new UserAccountEntity(EMAIL, "private_nickname", "hash", 5);

        String logs = captureLogs(() -> service.sendPasswordReset(user, TOKEN));

        assertFalse(logs.contains(TOKEN));
        assertFalse(logs.contains(EMAIL));
        assertTrue(logs.contains("error_type=MailSendException"));
    }

    private static AccountSecurityMailService mailService(
            ObjectProvider<JavaMailSender> provider,
            boolean enabled,
            boolean preview
    ) {
        return new AccountSecurityMailService(
                provider,
                enabled,
                preview,
                "no-reply@matmastart.test",
                "smtp.example.test",
                "smtp-user",
                "smtp-password",
                true,
                "http://localhost:3000",
                new ApplicationMonitoringService(new SimpleMeterRegistry())
        );
    }

    @SuppressWarnings("unchecked")
    private static ObjectProvider<JavaMailSender> providerWith(JavaMailSender sender) {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        return provider;
    }

    private static String captureLogs(Runnable action) {
        Logger mailLogger = (Logger) LoggerFactory.getLogger(AccountSecurityMailService.class);
        Logger auditLogger = (Logger) LoggerFactory.getLogger("security.audit");
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        mailLogger.addAppender(appender);
        auditLogger.addAppender(appender);
        try {
            action.run();
            return appender.list.stream()
                    .map(ILoggingEvent::getFormattedMessage)
                    .collect(Collectors.joining("\n"));
        } finally {
            mailLogger.detachAppender(appender);
            auditLogger.detachAppender(appender);
            appender.stop();
        }
    }
}
