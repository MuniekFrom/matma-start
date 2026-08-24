package pl.matematykapodstawowka.account.security;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.monitoring.ApplicationMonitoringService;
import pl.matematykapodstawowka.monitoring.MailMessageType;

@Service
public class AccountSecurityMailService {

    private static final Logger log = LoggerFactory.getLogger(AccountSecurityMailService.class);

    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final boolean logPreview;
    private final boolean smtpConfigured;
    private final String from;
    private final String frontendUrl;
    private final ApplicationMonitoringService monitoring;

    public AccountSecurityMailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.mail.enabled:false}") boolean enabled,
            @Value("${app.mail.log-preview:false}") boolean logPreview,
            @Value("${app.mail.from:no-reply@matmastart.local}") String from,
            @Value("${spring.mail.host:}") String smtpHost,
            @Value("${spring.mail.username:}") String smtpUsername,
            @Value("${spring.mail.password:}") String smtpPassword,
            @Value("${spring.mail.properties.mail.smtp.auth:true}") boolean smtpAuth,
            @Value("${app.frontend-url:http://localhost:3000}") String frontendUrl,
            ApplicationMonitoringService monitoring
    ) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.enabled = enabled;
        this.logPreview = logPreview;
        this.smtpConfigured = hasText(smtpHost)
                && hasText(from)
                && (!smtpAuth || (hasText(smtpUsername) && hasText(smtpPassword)));
        this.from = from;
        this.frontendUrl = stripTrailingSlash(frontendUrl);
        this.monitoring = monitoring;
    }

    @PostConstruct
    void validateConfiguration() {
        if (enabled && mailSender == null) {
            throw new IllegalStateException("MAIL_ENABLED=true, ale JavaMailSender nie jest dostępny.");
        }
        if (enabled && !smtpConfigured) {
            throw new IllegalStateException("MAIL_ENABLED=true, ale konfiguracja SMTP jest niepełna. Sprawdź MAIL_HOST, MAIL_FROM oraz dane logowania SMTP.");
        }
        if (enabled) {
            log.info("Wysyłka wiadomości bezpieczeństwa przez SMTP jest włączona (nadawca: {}).", maskEmail(from));
        } else if (logPreview) {
            log.info("Wysyłka SMTP jest wyłączona. Konsola pokaże wyłącznie metadane zdarzeń, bez linków, kodów i danych odbiorcy.");
        }
    }

    public void sendVerification(UserAccountEntity user, String token) {
        String link = link("/weryfikacja-email", token);
        send(user.getEmail(), "Potwierdź adres e-mail — Matma Start", """
                Cześć %s!

                Potwierdź adres e-mail, aby aktywować konto:
                %s

                Link jest jednorazowy i wygasa po 24 godzinach.
                Jeśli to nie Ty zakładałeś konto, zignoruj tę wiadomość.
                """.formatted(user.getNickname(), link), MailMessageType.EMAIL_VERIFICATION);
    }

    public void sendGuardianConsent(UserAccountEntity user, String token) {
        String link = link("/zgoda-opiekuna", token);
        send(user.getGuardianEmail(), "Zatwierdź konto ucznia — Matma Start", """
                Dzień dobry!

                Uczeń o nicku „%s” (klasa %s) podał ten adres jako kontakt do rodzica lub opiekuna.
                Przed aktywacją konta przeczytaj informacje o przetwarzaniu danych i potwierdź zgodę:
                %s

                Link jest jednorazowy i wygasa po 24 godzinach.
                Jeśli nie rozpoznajesz tej rejestracji, nie zatwierdzaj konta i zignoruj wiadomość.
                """.formatted(user.getNickname(), user.getGradeNumber(), link), MailMessageType.GUARDIAN_CONSENT);
    }

    public void sendPasswordReset(UserAccountEntity user, String token) {
        String link = link("/reset-hasla", token);
        send(user.getContactEmail(), "Ustaw nowe hasło — Matma Start", """
                %s

                Otrzymaliśmy prośbę o ustawienie nowego hasła dla konta „%s”:
                %s

                Link jest jednorazowy i wygasa po 30 minutach.
                Jeśli nie prosiłeś o zmianę hasła, nic nie rób.
                """.formatted(
                        user.isRequiresParentalConsent() ? "Dzień dobry!" : "Cześć " + user.getNickname() + "!",
                        user.getNickname(),
                        link
                ), MailMessageType.PASSWORD_RESET);
    }

    public void sendAdminCode(UserAccountEntity user, String code) {
        send(user.getContactEmail(), "Kod logowania administratora — Matma Start", """
                Twój jednorazowy kod logowania administratora:

                %s

                Kod wygasa po 10 minutach. Nie przekazuj go nikomu.
                Jeśli nie próbowałeś się logować, zmień hasło administratora.
                """.formatted(code), MailMessageType.ADMIN_CODE);
    }

    public MailDeliveryStatusResponse deliveryStatus() {
        boolean deliveryEnabled = enabled && mailSender != null && smtpConfigured;
        return new MailDeliveryStatusResponse(deliveryEnabled, !deliveryEnabled && logPreview);
    }

    private String link(String path, String token) {
        return UriComponentsBuilder.fromUriString(frontendUrl)
                .path(path)
                .queryParam("token", token)
                .build()
                .toUriString();
    }

    private void send(String recipient, String subject, String body, MailMessageType messageType) {
        if (enabled && mailSender != null && smtpConfigured) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(from);
                message.setTo(recipient);
                message.setSubject(subject);
                message.setText(body);
                mailSender.send(message);
                monitoring.mailDelivered(messageType);
                return;
            } catch (MailException exception) {
                // Treść wyjątku SMTP może zawierać adres odbiorcy lub dane serwera.
                // Do audytu zapisujemy jedynie bezpieczny typ błędu.
                monitoring.mailFailed(messageType, exception.getClass());
                return;
            }
        } else if (enabled) {
            monitoring.mailFailed(messageType, IllegalStateException.class);
            return;
        }

        monitoring.mailSkipped(messageType);
        if (logPreview) {
            log.warn("event=mail_preview outcome=redacted message_type={}", messageType.metricValue());
        }
    }

    static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) return "***" + email.substring(Math.max(at, 0));
        return email.substring(0, 1) + "***" + email.substring(at);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String stripTrailingSlash(String value) {
        if (!hasText(value)) return value;
        String result = value.trim();
        while (result.endsWith("/")) result = result.substring(0, result.length() - 1);
        return result;
    }
}
