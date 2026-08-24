package pl.matematykapodstawowka.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductionConfigurationValidatorTest {

    @Test
    void acceptsCompleteSecureProductionConfiguration() {
        var validator = new ProductionConfigurationValidator(validEnvironment());

        assertDoesNotThrow(validator::afterPropertiesSet);
    }

    @Test
    void rejectsMissingDatabasePassword() {
        MockEnvironment environment = validEnvironment()
                .withProperty("spring.datasource.password", "");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                new ProductionConfigurationValidator(environment)::afterPropertiesSet
        );

        assertTrue(exception.getMessage().contains("DB_PASSWORD"));
    }

    @Test
    void rejectsLocalFrontendAndInsecureDatabaseConnections() {
        MockEnvironment localFrontend = validEnvironment()
                .withProperty("app.frontend-url", "http://localhost:3000");
        assertThrows(
                IllegalStateException.class,
                new ProductionConfigurationValidator(localFrontend)::afterPropertiesSet
        );

        MockEnvironment insecureDatabase = validEnvironment()
                .withProperty("spring.datasource.url", "jdbc:mysql://db.internal/matematyka?useSSL=false");
        assertThrows(
                IllegalStateException.class,
                new ProductionConfigurationValidator(insecureDatabase)::afterPropertiesSet
        );
    }

    @Test
    void rejectsDisabledMailAndShortMonitoringToken() {
        MockEnvironment disabledMail = validEnvironment()
                .withProperty("app.mail.enabled", "false");
        assertThrows(
                IllegalStateException.class,
                new ProductionConfigurationValidator(disabledMail)::afterPropertiesSet
        );

        MockEnvironment shortToken = validEnvironment()
                .withProperty("app.monitoring.token", "too-short");
        assertThrows(
                IllegalStateException.class,
                new ProductionConfigurationValidator(shortToken)::afterPropertiesSet
        );
    }

    @Test
    void rejectsInsecureSessionCookiesAndInvalidSessionTimeout() {
        MockEnvironment insecureCookie = validEnvironment()
                .withProperty("server.servlet.session.cookie.secure", "false");
        assertThrows(
                IllegalStateException.class,
                new ProductionConfigurationValidator(insecureCookie)::afterPropertiesSet
        );

        MockEnvironment excessiveTimeout = validEnvironment()
                .withProperty("server.servlet.session.timeout", "24h");
        assertThrows(
                IllegalStateException.class,
                new ProductionConfigurationValidator(excessiveTimeout)::afterPropertiesSet
        );

        MockEnvironment localhostCors = validEnvironment()
                .withProperty("app.cors.allow-localhost", "true");
        assertThrows(
                IllegalStateException.class,
                new ProductionConfigurationValidator(localhostCors)::afterPropertiesSet
        );
    }

    private MockEnvironment validEnvironment() {
        return new MockEnvironment()
                .withProperty("app.frontend-url", "https://matmastart.pl")
                .withProperty("app.cors.allow-localhost", "false")
                .withProperty("spring.datasource.url", "jdbc:mysql://db.internal:3306/matematyka")
                .withProperty("spring.datasource.username", "matmastart_app")
                .withProperty("spring.datasource.password", "a-long-database-password")
                .withProperty("spring.datasource.hikari.data-source-properties.sslMode", "VERIFY_IDENTITY")
                .withProperty("app.mail.enabled", "true")
                .withProperty("app.mail.log-preview", "false")
                .withProperty("spring.mail.properties.mail.smtp.auth", "true")
                .withProperty("spring.mail.properties.mail.smtp.starttls.enable", "true")
                .withProperty("spring.mail.properties.mail.smtp.starttls.required", "true")
                .withProperty("spring.mail.host", "smtp.example.pl")
                .withProperty("spring.mail.username", "konto@example.pl")
                .withProperty("spring.mail.password", "a-mail-application-password")
                .withProperty("app.mail.from", "konto@example.pl")
                .withProperty("app.security.secure-cookies", "true")
                .withProperty("server.servlet.session.cookie.secure", "true")
                .withProperty("server.servlet.session.cookie.http-only", "true")
                .withProperty("server.servlet.session.cookie.same-site", "lax")
                .withProperty("server.servlet.session.cookie.name", "__Host-MATMASTART_SESSION")
                .withProperty("server.servlet.session.cookie.path", "/")
                .withProperty("server.servlet.session.timeout", "30m")
                .withProperty("server.forward-headers-strategy", "framework")
                .withProperty("app.monitoring.token", "0123456789abcdef0123456789abcdef");
    }
}
