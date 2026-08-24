package pl.matematykapodstawowka.admin;

import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.account.persistence.UserRole;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.mail.enabled=true",
        "app.mail.log-preview=false",
        "spring.mail.host=smtp.test.local",
        "spring.mail.username=test-user",
        "spring.mail.password=test-password"
})
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AdminApiTest {

    private static final String PASSWORD = "Bezpieczne123!!";

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private JavaMailSender mailSender;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        clearInvocations(mailSender);
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void shouldRejectAdminApiForStudent() throws Exception {
        saveUser("student-access@example.pl", "student_access", UserRole.STUDENT, 4);
        MockHttpSession session = login("student_access");

        mockMvc.perform(get("/api/admin/users").session(session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(get("/api/admin/content/overview").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminToSearchUpdateBlockAndDeleteUsers() throws Exception {
        UserAccountEntity administrator = saveUser("admin-test@example.pl", "admin_test", UserRole.ADMIN, 6);
        UserAccountEntity student = saveUser("managed-student@example.pl", "managed_student", UserRole.STUDENT, 5);
        MockHttpSession session = login("admin_test");

        mockMvc.perform(get("/api/admin/overview").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.admins").value(1))
                .andExpect(jsonPath("$.students").value(1));

        mockMvc.perform(get("/api/admin/users")
                        .session(session)
                        .param("query", "managed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.users[0].nickname").value("managed_student"));

        mockMvc.perform(patch("/api/admin/users/{id}", student.getId())
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "TUTOR",
                                  "gradeNumber": 7,
                                  "enabled": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("TUTOR"))
                .andExpect(jsonPath("$.gradeNumber").value(7))
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "managed_student")
                        .param("password", PASSWORD))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/admin/users/{id}", administrator.getId())
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));

        mockMvc.perform(delete("/api/admin/users/{id}", student.getId())
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isNoContent());

        assertFalse(userAccountRepository.existsById(student.getId()));
    }

    @Test
    void shouldAllowAdministratorWithoutAssignedGrade() throws Exception {
        UserAccountEntity administrator = saveUser("admin-no-grade@example.pl", "admin_no_grade", UserRole.ADMIN, null);
        MockHttpSession session = login("admin_no_grade");

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.gradeNumber").doesNotExist());

        mockMvc.perform(patch("/api/admin/users/{id}", administrator.getId())
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "ADMIN",
                                  "gradeNumber": null,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradeNumber").doesNotExist());
    }

    @Test
    void shouldAllowAdminToCreateAndEditLessonsExercisesAnswersAndExplanations() throws Exception {
        saveUser("content-admin@example.pl", "content_admin", UserRole.ADMIN, null);
        MockHttpSession session = login("content_admin");

        mockMvc.perform(get("/api/admin/content/overview").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topics").isNumber())
                .andExpect(jsonPath("$.lessons").isNumber())
                .andExpect(jsonPath("$.exercises").isNumber())
                .andExpect(jsonPath("$.draftExercises").isNumber())
                .andExpect(jsonPath("$.verifiedExercises").isNumber())
                .andExpect(jsonPath("$.publishedExercises").isNumber())
                .andExpect(jsonPath("$.qualityIssues").isNumber());

        mockMvc.perform(put("/api/admin/content/lessons/l4-fractions-basics")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Ułamki zwykłe — lekcja administratora",
                                  "introduction": "Nowe, prostsze wprowadzenie zapisane z panelu.",
                                  "steps": ["Znajdź licznik.", "Znajdź mianownik."],
                                  "examples": ["3/4 oznacza trzy z czterech części."],
                                  "prerequisites": ["Dzielenie całości na równe części"],
                                  "conceptExplanation": "Ułamek opisuje część całości.",
                                  "keyTerms": [{"term":"licznik","definition":"Liczba nad kreską ułamkową."}],
                                  "realLifeContext": "Podział pizzy na równe kawałki.",
                                  "whyItWorks": "Mianownik określa wszystkie równe części, a licznik wybrane części.",
                                  "quickCheckQuestion": "Co oznacza mianownik?",
                                  "quickCheckAnswer": "Liczbę wszystkich równych części."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Ułamki zwykłe — lekcja administratora"))
                .andExpect(jsonPath("$.keyTerms[0].term").value("licznik"));

        MvcResult createdExercise = mockMvc.perform(post("/api/admin/content/lessons/l4-fractions-basics/exercises")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "exerciseType": "PRACTICE",
                                  "instruction": "Oblicz.",
                                  "question": "Ile to 6 · 7?",
                                  "difficulty": "EASY",
                                  "hint": "Dodaj siedem sześć razy.",
                                  "acceptedAnswers": ["42", "42,0"],
                                  "explanation": "6 · 7 = 42, ponieważ sześć grup po siedem daje 42.",
                                  "qualityStatus": "DRAFT"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.acceptedAnswers.length()").value(2))
                .andExpect(jsonPath("$.qualityStatus").value("DRAFT"))
                .andExpect(jsonPath("$.qualityComplete").value(true))
                .andExpect(jsonPath("$.qualityIssues.length()").value(0))
                .andReturn();

        String createdBody = createdExercise.getResponse().getContentAsString();
        String exerciseId = createdBody.replaceAll(".*\\\"id\\\":\\\"([^\\\"]+)\\\".*", "$1");
        mockMvc.perform(post("/api/exercises/{exerciseId}/check", exerciseId)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"42\"}"))
                .andExpect(status().isNotFound());

        String verifiedExercise = """
                {
                  "exerciseType": "PRACTICE",
                  "instruction": "Oblicz.",
                  "question": "Ile to 6 · 7?",
                  "difficulty": "EASY",
                  "hint": "Dodaj siedem sześć razy.",
                  "acceptedAnswers": ["42", "42,0"],
                  "explanation": "6 · 7 = 42, ponieważ sześć grup po siedem daje 42.",
                  "qualityStatus": "VERIFIED"
                }
                """;
        mockMvc.perform(put("/api/admin/content/exercises/{exerciseId}", exerciseId)
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(verifiedExercise))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.qualityStatus").value("VERIFIED"));

        mockMvc.perform(post("/api/exercises/{exerciseId}/check", exerciseId)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"42\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/admin/content/exercises/{exerciseId}", exerciseId)
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(verifiedExercise.replace("\"VERIFIED\"", "\"PUBLISHED\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.qualityStatus").value("PUBLISHED"));

        mockMvc.perform(post("/api/exercises/{exerciseId}/check", exerciseId)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"42\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.explanation").value("6 · 7 = 42, ponieważ sześć grup po siedem daje 42."));

        mockMvc.perform(post("/api/admin/content/topics/g4-fractions/lessons")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Nowa lekcja z panelu",
                                  "introduction": "Wprowadzenie do nowej lekcji.",
                                  "steps": ["Krok pierwszy."],
                                  "examples": ["Przykład pierwszy."],
                                  "prerequisites": [],
                                  "conceptExplanation": "Wyjaśnienie nowego pojęcia.",
                                  "keyTerms": [],
                                  "realLifeContext": "Przykład z codziennego życia.",
                                  "whyItWorks": "Uzasadnienie metody.",
                                  "quickCheckQuestion": "Pytanie kontrolne?",
                                  "quickCheckAnswer": "Poprawna odpowiedź."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.topicId").value("g4-fractions"))
                .andExpect(jsonPath("$.title").value("Nowa lekcja z panelu"));
    }

    private UserAccountEntity saveUser(String email, String nickname, UserRole role, Integer gradeNumber) {
        UserAccountEntity user = new UserAccountEntity(
                email,
                nickname,
                passwordEncoder.encode(PASSWORD),
                gradeNumber
        );
        user.updateAdministration(role, gradeNumber, true);
        return userAccountRepository.save(user);
    }

    private MockHttpSession login(String identifier) throws Exception {
        UserAccountEntity user = userAccountRepository
                .findByEmailIgnoreCaseOrNicknameIgnoreCase(identifier, identifier)
                .orElseThrow();
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", identifier)
                        .param("password", PASSWORD))
                .andExpect(status().is(user.getRole() == UserRole.ADMIN ? 202 : 200))
                .andReturn();
        if (user.getRole() != UserRole.ADMIN) {
            return (MockHttpSession) result.getRequest().getSession(false);
        }

        String challengeId = extract(Pattern.compile("\\\"challengeId\\\":\\\"([^\\\"]+)"), result.getResponse().getContentAsString());
        var captor = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        String code = extract(Pattern.compile("(?m)^([0-9]{6})$"), captor.getValue().getText());

        MvcResult verified = mockMvc.perform(post("/api/auth/admin-code")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeId\":\"" + challengeId + "\",\"code\":\"" + code + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) verified.getRequest().getSession(false);
    }

    private String extract(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text == null ? "" : text);
        if (!matcher.find()) throw new AssertionError("Nie znaleziono oczekiwanej wartości.");
        return matcher.group(1);
    }
}
