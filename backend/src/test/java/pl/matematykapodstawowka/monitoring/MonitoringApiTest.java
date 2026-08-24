package pl.matematykapodstawowka.monitoring;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "management.endpoints.web.exposure.include=health,prometheus",
        "app.monitoring.token=test-monitoring-token-with-at-least-32-characters"
})
class MonitoringApiTest {

    private static final String TOKEN = "test-monitoring-token-with-at-least-32-characters";

    @Autowired private WebApplicationContext applicationContext;
    @Autowired private ApplicationMonitoringService monitoring;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void shouldKeepHealthPublicAndProtectPrometheusMetrics() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));

        mockMvc.perform(get("/actuator/prometheus")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer wrong-token"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/actuator/prometheus")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN))
                .andExpect(status().isOk());
    }

    @Test
    void shouldExposeOnlyLowCardinalitySecurityMetrics() throws Exception {
        monitoring.authenticationFailed(false);
        monitoring.mailFailed(MailMessageType.PASSWORD_RESET, IllegalStateException.class);

        mockMvc.perform(get("/actuator/prometheus")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("matmastart_authentication_attempts_total")))
                .andExpect(content().string(containsString("method=\"password\"")))
                .andExpect(content().string(containsString("outcome=\"failure\"")))
                .andExpect(content().string(containsString("matmastart_mail_delivery_total")))
                .andExpect(content().string(containsString("message_type=\"password_reset\"")));
    }
}
