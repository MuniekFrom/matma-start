package pl.matematykapodstawowka.account.privacy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.privacy.require-registration-consents=true")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AccountPrivacyApiTest {

    @Autowired WebApplicationContext applicationContext;
    @Autowired UserAccountRepository userRepository;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    @AfterEach
    void cleanUp() {
        userRepository.findByEmailIgnoreCase("privacy@example.pl").ifPresent(userRepository::delete);
    }

    @Test
    void shouldExportSafeCopyAndDeleteWholeAccountAfterDoubleConfirmation() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"privacy@example.pl","nickname":"privacy_student","password":"Bezpieczne123!!","gradeNumber":6,
                 "termsAccepted":true,"privacyNoticeAcknowledged":true}
                """)).andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/auth/login").with(csrf())
                        .param("identifier", "privacy_student").param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(get("/api/profile/data-export").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("matma-start-moje-dane.json")))
                .andExpect(content().string(containsString("privacy@example.pl")))
                .andExpect(content().string(containsString("exerciseAttempts")))
                .andExpect(content().string(not(containsString("password_hash"))))
                .andExpect(content().string(not(containsString("Bezpieczne123!!"))))
                .andExpect(content().string(not(containsString("token_hash"))));

        mockMvc.perform(delete("/api/profile/account").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"zle\",\"confirmation\":\"USUŃ KONTO\"}"))
                .andExpect(status().isBadRequest());
        assertTrue(userRepository.existsByEmailIgnoreCase("privacy@example.pl"));

        mockMvc.perform(delete("/api/profile/account").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Bezpieczne123!!\",\"confirmation\":\"USUŃ KONTO\"}"))
                .andExpect(status().isNoContent());
        assertTrue(userRepository.findByEmailIgnoreCase("privacy@example.pl").isEmpty());
    }
}
