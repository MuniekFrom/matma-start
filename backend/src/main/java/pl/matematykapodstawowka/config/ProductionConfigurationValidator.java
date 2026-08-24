package pl.matematykapodstawowka.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.convert.DurationStyle;
import org.springframework.core.env.Environment;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;

@Component
@Profile("production")
public class ProductionConfigurationValidator implements InitializingBean {

    private static final Set<String> SECURE_MYSQL_SSL_MODES = Set.of("REQUIRED", "VERIFY_CA", "VERIFY_IDENTITY");
    private static final int MINIMUM_MONITORING_TOKEN_LENGTH = 32;

    private final Environment environment;

    public ProductionConfigurationValidator(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        validateFrontendUrl(required("app.frontend-url", "APP_FRONTEND_URL"));
        validateDatabase();
        validateMail();
        validateSessionAndProxy();

        String monitoringToken = required("app.monitoring.token", "MONITORING_TOKEN");
        if (monitoringToken.length() < MINIMUM_MONITORING_TOKEN_LENGTH) {
            fail("MONITORING_TOKEN musi mieć co najmniej 32 znaki.");
        }
    }

    private void validateFrontendUrl(String frontendUrl) {
        try {
            URI uri = new URI(frontendUrl);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null || host.isBlank()) {
                fail("APP_FRONTEND_URL musi być pełnym adresem HTTPS.");
            }
            if (isLocalHost(host)) {
                fail("APP_FRONTEND_URL w profilu production nie może wskazywać na localhost.");
            }
            if (uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                    || (uri.getPath() != null && !uri.getPath().isBlank() && !"/".equals(uri.getPath()))) {
                fail("APP_FRONTEND_URL musi wskazywać na główny adres strony bez ścieżki, zapytania i fragmentu.");
            }
        } catch (URISyntaxException exception) {
            fail("APP_FRONTEND_URL nie jest poprawnym adresem URL.");
        }
    }

    private void validateDatabase() {
        String databaseUrl = required("spring.datasource.url", "DB_URL");
        required("spring.datasource.username", "DB_USERNAME");
        required("spring.datasource.password", "DB_PASSWORD");

        if (!databaseUrl.toLowerCase(Locale.ROOT).startsWith("jdbc:mysql://")) {
            fail("DB_URL w profilu production musi wskazywać na bazę MySQL.");
        }

        String lowerUrl = databaseUrl.toLowerCase(Locale.ROOT);
        if (lowerUrl.contains("usessl=false") || lowerUrl.contains("sslmode=disabled") || lowerUrl.contains("sslmode=preferred")) {
            fail("DB_URL nie może wyłączać ani osłabiać szyfrowania połączenia z bazą.");
        }

        String sslMode = required("spring.datasource.hikari.data-source-properties.sslMode", "DB_SSL_MODE")
                .toUpperCase(Locale.ROOT);
        if (!SECURE_MYSQL_SSL_MODES.contains(sslMode)) {
            fail("DB_SSL_MODE musi mieć wartość REQUIRED, VERIFY_CA albo VERIFY_IDENTITY.");
        }
    }

    private void validateMail() {
        requireBoolean("app.mail.enabled", true, "W profilu production wysyłanie poczty musi być włączone.");
        requireBoolean("app.mail.log-preview", false, "W profilu production podgląd tokenów w logach musi być wyłączony.");
        requireBoolean("spring.mail.properties.mail.smtp.auth", true, "SMTP w produkcji musi wymagać uwierzytelnienia.");
        requireBoolean("spring.mail.properties.mail.smtp.starttls.enable", true, "STARTTLS dla SMTP musi być włączony.");
        requireBoolean("spring.mail.properties.mail.smtp.starttls.required", true, "STARTTLS dla SMTP musi być wymagany.");

        String mailHost = required("spring.mail.host", "MAIL_HOST");
        if (isLocalHost(mailHost)) {
            fail("MAIL_HOST w profilu production nie może wskazywać na localhost.");
        }
        required("spring.mail.username", "MAIL_USERNAME");
        required("spring.mail.password", "MAIL_PASSWORD");
        required("app.mail.from", "MAIL_FROM");
    }

    private void validateSessionAndProxy() {
        requireBoolean("app.cors.allow-localhost", false, "CORS w produkcji nie może dopuszczać localhost.");
        requireBoolean("app.security.secure-cookies", true, "Bezpieczne cookies muszą być włączone.");
        requireBoolean("server.servlet.session.cookie.secure", true, "Cookie sesji musi mieć flagę Secure.");
        requireBoolean("server.servlet.session.cookie.http-only", true, "Cookie sesji musi mieć flagę HttpOnly.");

        String sameSite = required("server.servlet.session.cookie.same-site", "SESSION_COOKIE_SAME_SITE");
        if (!"lax".equalsIgnoreCase(sameSite)) {
            fail("Cookie sesji musi używać SameSite=Lax.");
        }

        String cookieName = required("server.servlet.session.cookie.name", "SESSION_COOKIE_NAME");
        if (!cookieName.startsWith("__Host-")) {
            fail("Nazwa cookie sesji musi zaczynać się od __Host-.");
        }
        if (!"/".equals(required("server.servlet.session.cookie.path", "SESSION_COOKIE_PATH"))) {
            fail("Cookie sesji musi mieć ścieżkę /.");
        }
        String cookieDomain = environment.getProperty("server.servlet.session.cookie.domain");
        if (cookieDomain != null && !cookieDomain.isBlank()) {
            fail("Cookie sesji z prefiksem __Host- nie może mieć ustawionej domeny.");
        }

        Duration timeout;
        try {
            timeout = DurationStyle.detectAndParse(required("server.servlet.session.timeout", "SESSION_TIMEOUT"));
        } catch (IllegalArgumentException exception) {
            fail("SESSION_TIMEOUT ma nieprawidłowy format, np. poprawna wartość to 30m.");
            return;
        }
        if (timeout.compareTo(Duration.ofMinutes(5)) < 0 || timeout.compareTo(Duration.ofHours(12)) > 0) {
            fail("SESSION_TIMEOUT musi mieścić się w zakresie od 5 minut do 12 godzin.");
        }

        String forwardStrategy = required("server.forward-headers-strategy", "FORWARD_HEADERS_STRATEGY");
        if (!"framework".equalsIgnoreCase(forwardStrategy)) {
            fail("Profil production musi używać server.forward-headers-strategy=framework.");
        }
    }

    private String required(String propertyName, String environmentName) {
        String value = environment.getProperty(propertyName);
        if (value == null || value.isBlank()) {
            fail("Brakuje wymaganej zmiennej " + environmentName + ".");
        }
        return value.trim();
    }

    private void requireBoolean(String propertyName, boolean expected, String message) {
        Boolean value = environment.getProperty(propertyName, Boolean.class);
        if (value == null || value != expected) {
            fail(message);
        }
    }

    private boolean isLocalHost(String host) {
        String normalized = host == null ? "" : host.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("localhost") || normalized.equals("127.0.0.1") || normalized.equals("::1");
    }

    private void fail(String reason) {
        throw new IllegalStateException("Nieprawidłowa konfiguracja produkcyjna: " + reason);
    }
}
