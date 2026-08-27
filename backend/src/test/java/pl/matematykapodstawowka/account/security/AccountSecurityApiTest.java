package pl.matematykapodstawowka.account.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.account.persistence.UserRole;
import pl.matematykapodstawowka.account.persistence.ParentalConsentStatus;
import pl.matematykapodstawowka.account.security.persistence.AccountSecurityTokenRepository;
import pl.matematykapodstawowka.account.security.persistence.LoginAttemptLimitRepository;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitRepository;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.security.require-email-verification=true",
        "app.mail.enabled=true",
        "app.mail.log-preview=false",
        "spring.mail.host=smtp.test.local",
        "spring.mail.username=test-user",
        "spring.mail.password=test-password",
        "app.privacy.require-registration-consents=true",
        "app.privacy.require-age-declaration=true"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AccountSecurityApiTest {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final Pattern CODE_PATTERN = Pattern.compile("(?m)^([0-9]{6})$");

    @Autowired private WebApplicationContext applicationContext;
    @Autowired private UserAccountRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AccountSecurityTokenRepository tokenRepository;
    @Autowired private LoginAttemptLimitRepository loginAttemptRepository;
    @Autowired private RequestRateLimitRepository requestRateLimitRepository;
    @MockitoBean private JavaMailSender mailSender;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        requestRateLimitRepository.deleteAll();
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @AfterEach
    void cleanSecurityTestData() {
        tokenRepository.deleteAll();
        loginAttemptRepository.deleteAll();
        requestRateLimitRepository.deleteAll();
        userRepository.findByEmailIgnoreCase("security-student@example.pl").ifPresent(userRepository::delete);
        userRepository.findByEmailIgnoreCase("secure-admin@example.pl").ifPresent(userRepository::delete);
        userRepository.findByNicknameIgnoreCase("guardian_student").ifPresent(userRepository::delete);
        userRepository.findByNicknameIgnoreCase("guardian_sibling").ifPresent(userRepository::delete);
    }

    @Test
    void shouldExposeConfiguredMailDeliveryStatus() throws Exception {
        mockMvc.perform(get("/api/auth/mail-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryEnabled").value(true))
                .andExpect(jsonPath("$.localPreviewEnabled").value(false));
    }

    @Test
    void shouldSendAdditionalSecurityHeadersInReportOnlyMode() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy-Report-Only", org.hamcrest.Matchers.containsString("default-src 'none'")))
                .andExpect(header().doesNotExist("Content-Security-Policy"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("Permissions-Policy", org.hamcrest.Matchers.containsString("camera=()")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }

    @Test
    void shouldVerifyEmailResetPasswordAndExpireOldSession() throws Exception {
        register("security-student@example.pl", "security_student");
        SimpleMailMessage verificationMail = lastMail(1);
        String verificationToken = extract(TOKEN_PATTERN, verificationMail.getText());

        login("security_student", "Bezpieczne123!!").andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/verify-email").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + verificationToken + "\"}"))
                .andExpect(status().isOk());

        MvcResult login = login("security_student", "Bezpieczne123!!")
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession oldSession = (MockHttpSession) login.getRequest().getSession(false);

        MvcResult existingAccountResponse = mockMvc.perform(post("/api/auth/password/forgot").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"security-student@example.pl\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").exists())
                .andReturn();
        MvcResult missingAccountResponse = mockMvc.perform(post("/api/auth/password/forgot").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"missing-account@example.pl\"}"))
                .andExpect(status().isAccepted())
                .andReturn();
        assertEquals(existingAccountResponse.getResponse().getContentAsString(), missingAccountResponse.getResponse().getContentAsString());
        String resetToken = extract(TOKEN_PATTERN, lastMail(2).getText());

        mockMvc.perform(post("/api/auth/password/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + resetToken + "\",\"newPassword\":\"Krotkie12!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/auth/password/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + resetToken + "\",\"newPassword\":\"NoweBezpieczneHaslo123!\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/password/reset").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + resetToken + "\",\"newPassword\":\"InneBezpieczneHaslo123!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SECURITY_TOKEN"));

        mockMvc.perform(get("/api/auth/me").session(oldSession)).andExpect(status().isUnauthorized());
        login("security_student", "Bezpieczne123!!").andExpect(status().isUnauthorized());
        login("security_student", "NoweBezpieczneHaslo123!").andExpect(status().isOk());
    }

    @Test
    void shouldRequireGuardianConsentForStudentUnder16() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                {"email":null,"guardianEmail":"guardian@example.pl","under16":true,
                 "nickname":"guardian_student","password":"Bezpieczne123!!","gradeNumber":5,
                 "termsAccepted":true,"privacyNoticeAcknowledged":true}
                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("guardian@example.pl"))
                .andExpect(jsonPath("$.guardianManaged").value(true))
                .andExpect(jsonPath("$.parentalConsentStatus").value("PENDING"));

        SimpleMailMessage consentMail = lastMail(1);
        assertEquals("guardian@example.pl", consentMail.getTo()[0]);
        String consentToken = extract(TOKEN_PATTERN, consentMail.getText());

        login("guardian_student", "Bezpieczne123!!").andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/guardian-consent").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","guardianConfirmed":true,
                                 "termsAccepted":true,"privacyNoticeAcknowledged":true}
                                """.formatted(consentToken)))
                .andExpect(status().isOk());

        var student = userRepository.findByNicknameIgnoreCase("guardian_student").orElseThrow();
        assertNull(student.getEmail());
        assertEquals("guardian@example.pl", student.getGuardianEmail());
        assertEquals(ParentalConsentStatus.CONSENTED, student.getParentalConsentStatus());

        login("guardian_student", "Bezpieczne123!!").andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                {"email":null,"guardianEmail":"guardian@example.pl","under16":true,
                 "nickname":"guardian_sibling","password":"Bezpieczne123!!","gradeNumber":3,
                 "termsAccepted":true,"privacyNoticeAcknowledged":true}
                """))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldBlockRepeatedFailuresAndRequireAdminEmailCode() throws Exception {
        for (int attempt = 1; attempt <= 5; attempt++) {
            login("bruteforce@example.pl", "zle-haslo")
                    .andExpect(status().is(attempt == 5 ? 429 : 401));
        }

        UserAccountEntity administrator = new UserAccountEntity("secure-admin@example.pl", "secure_admin", passwordEncoder.encode("Bezpieczne123!!"), null);
        administrator.verifyEmail();
        administrator.updateAdministration(UserRole.ADMIN, null, true);
        userRepository.save(administrator);

        MvcResult firstStep = login("secure_admin", "Bezpieczne123!!")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.requiresAdminCode").value(true))
                .andReturn();
        String challengeId = extract(Pattern.compile("\\\"challengeId\\\":\\\"([^\\\"]+)"), firstStep.getResponse().getContentAsString());
        String code = extract(CODE_PATTERN, lastMail(1).getText());

        MvcResult verifiedLogin = mockMvc.perform(post("/api/auth/admin-code").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challengeId + "\",\"code\":\"" + code + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession adminSession = (MockHttpSession) verifiedLogin.getRequest().getSession(false);
        mockMvc.perform(get("/api/auth/me").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.adminTwoFactorEnabled").value(true));

        mockMvc.perform(post("/api/auth/admin-code").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challengeId + "\",\"code\":\"" + code + "\"}"))
                .andExpect(status().isBadRequest());

        MvcResult secondStep = login("secure_admin", "Bezpieczne123!!")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.requiresAdminCode").value(true))
                .andReturn();
        String secondChallengeId = extract(Pattern.compile("\\\"challengeId\\\":\\\"([^\\\"]+)"), secondStep.getResponse().getContentAsString());
        String secondCode = extract(CODE_PATTERN, lastMail(2).getText());

        MvcResult secondVerifiedLogin = mockMvc.perform(post("/api/auth/admin-code").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + secondChallengeId + "\",\"code\":\"" + secondCode + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession secondAdminSession = (MockHttpSession) secondVerifiedLogin.getRequest().getSession(false);

        mockMvc.perform(get("/api/auth/me").session(adminSession)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me").session(secondAdminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    private org.springframework.test.web.servlet.ResultActions login(String identifier, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf()).param("identifier", identifier).param("password", password));
    }

    private void register(String email, String nickname) throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","guardianEmail":null,"under16":false,"nickname":"%s","password":"Bezpieczne123!!","gradeNumber":5,
                 "termsAccepted":true,"privacyNoticeAcknowledged":true}
                """.formatted(email, nickname))).andExpect(status().isCreated());
    }

    private SimpleMailMessage lastMail(int expectedCount) {
        var captor = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, timeout(3_000).times(expectedCount)).send(captor.capture());
        return captor.getAllValues().getLast();
    }

    private String extract(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text == null ? "" : text);
        if (!matcher.find()) throw new AssertionError("Nie znaleziono wartości w wiadomości: " + text);
        return matcher.group(1);
    }
}
