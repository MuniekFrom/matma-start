package pl.matematykapodstawowka.account.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.account.persistence.UserRole;
import pl.matematykapodstawowka.account.security.persistence.AccountSecurityTokenRepository;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitRepository;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.rate-limit.registration.ip-max=2",
        "app.rate-limit.registration.account-max=1",
        "app.rate-limit.password-reset.ip-max=2",
        "app.rate-limit.password-reset.account-max=1",
        "app.rate-limit.verification-resend.ip-max=2",
        "app.rate-limit.verification-resend.account-max=1",
        "app.rate-limit.admin-code-issue.ip-max=2",
        "app.rate-limit.admin-code-issue.account-max=1",
        "app.rate-limit.admin-code-verify.ip-max=2",
        "app.rate-limit.admin-code-verify.account-max=1",
        "app.rate-limit.answer-check.ip-max=2",
        "app.rate-limit.answer-check.account-max=2"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RequestRateLimitApiTest {

    @Autowired private WebApplicationContext applicationContext;
    @Autowired private RequestRateLimitRepository rateLimitRepository;
    @Autowired private AccountSecurityTokenRepository tokenRepository;
    @Autowired private UserAccountRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitRepository.deleteAll();
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @AfterEach
    void cleanUp() {
        tokenRepository.deleteAll();
        rateLimitRepository.deleteAll();
        userRepository.findByNicknameIgnoreCase("limited_user_1").ifPresent(userRepository::delete);
        userRepository.findByNicknameIgnoreCase("limited_user_2").ifPresent(userRepository::delete);
        userRepository.findByNicknameIgnoreCase("limited_user_3").ifPresent(userRepository::delete);
        userRepository.findByNicknameIgnoreCase("limited_admin").ifPresent(userRepository::delete);
    }

    @Test
    void shouldLimitRegistrationByAccountAndIp() throws Exception {
        register("limited-one@example.pl", "limited_user_1", "198.51.100.1")
                .andExpect(status().isCreated());
        register("limited-one@example.pl", "limited_user_2", "198.51.100.2")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));

        rateLimitRepository.deleteAll();
        register("limited-two@example.pl", "limited_user_2", "203.0.113.10")
                .andExpect(status().isCreated());
        register("limited-three@example.pl", "limited_user_3", "203.0.113.10")
                .andExpect(status().isCreated());
        register("limited-four@example.pl", "limited_user_4", "203.0.113.10")
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void shouldLimitPasswordResetAndVerificationResendWithoutRevealingAccount() throws Exception {
        postEmail("/api/auth/password/forgot", "unknown@example.pl", "198.51.100.10")
                .andExpect(status().isAccepted());
        postEmail("/api/auth/password/forgot", "unknown@example.pl", "198.51.100.11")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));

        postEmail("/api/auth/verification/resend", "another@example.pl", "198.51.100.10")
                .andExpect(status().isAccepted());
        postEmail("/api/auth/verification/resend", "another@example.pl", "198.51.100.11")
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void shouldLimitAdminCodeIssuingAndVerification() throws Exception {
        UserAccountEntity administrator = new UserAccountEntity(
                "limited-admin@example.pl",
                "limited_admin",
                passwordEncoder.encode("Bezpieczne123!!"),
                null
        );
        administrator.verifyEmail();
        administrator.updateAdministration(UserRole.ADMIN, null, true);
        userRepository.save(administrator);

        login("198.51.100.20").andExpect(status().isAccepted());
        login("198.51.100.21")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));

        String missingChallenge = "00000000-0000-0000-0000-000000000000";
        postJson("/api/auth/admin-code", "{\"challengeId\":\"" + missingChallenge + "\",\"code\":\"000000\"}", "198.51.100.30")
                .andExpect(status().isBadRequest());
        postJson("/api/auth/admin-code", "{\"challengeId\":\"" + missingChallenge + "\",\"code\":\"000000\"}", "198.51.100.31")
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void shouldLimitAnonymousAnswerChecksByIp() throws Exception {
        String body = "{\"answer\":\"1\"}";
        postJson("/api/exercises/e5-frac-5/check", body, "203.0.113.50").andExpect(status().isOk());
        postJson("/api/exercises/e5-frac-5/check", body, "203.0.113.50").andExpect(status().isOk());
        postJson("/api/exercises/e5-frac-5/check", body, "203.0.113.50")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    private org.springframework.test.web.servlet.ResultActions register(String email, String nickname, String ip) throws Exception {
        return postJson("/api/auth/register", """
                {"email":"%s","guardianEmail":null,"under16":false,"nickname":"%s",
                 "password":"Bezpieczne123!!","gradeNumber":5,
                 "termsAccepted":true,"privacyNoticeAcknowledged":true}
                """.formatted(email, nickname), ip);
    }

    private org.springframework.test.web.servlet.ResultActions postEmail(String path, String email, String ip) throws Exception {
        return postJson(path, "{\"email\":\"" + email + "\"}", ip);
    }

    private org.springframework.test.web.servlet.ResultActions login(String ip) throws Exception {
        return mockMvc.perform(withIp(post("/api/auth/login")
                .with(csrf())
                .param("identifier", "limited_admin")
                .param("password", "Bezpieczne123!!"), ip));
    }

    private org.springframework.test.web.servlet.ResultActions postJson(String path, String body, String ip) throws Exception {
        return mockMvc.perform(withIp(post(path)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body), ip));
    }

    private MockHttpServletRequestBuilder withIp(MockHttpServletRequestBuilder request, String ip) {
        return request.with(mockRequest -> {
            mockRequest.setRemoteAddr(ip);
            return mockRequest;
        });
    }
}
