package pl.matematykapodstawowka.diagnostic;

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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DiagnosticApiTest {

    @Autowired
    private WebApplicationContext applicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void shouldCreateBalancedDiagnosticAndSaveDescriptiveReport() throws Exception {
        mockMvc.perform(post("/api/diagnostics/start")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gradeNumber":4,"questionCount":18}
                                """))
                .andExpect(status().isUnauthorized());

        registerUser();
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "diagnoza_uczen")
                        .param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        MvcResult start = mockMvc.perform(post("/api/diagnostics/start")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gradeNumber":4,"questionCount":18}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradeNumber").value(4))
                .andExpect(jsonPath("$.questionCount").value(18))
                .andExpect(jsonPath("$.questions.length()").value(18))
                .andReturn();

        String startBody = start.getResponse().getContentAsString();
        Matcher sessionMatcher = Pattern.compile("\\\"sessionId\\\":(\\d+)").matcher(startBody);
        sessionMatcher.find();
        long sessionId = Long.parseLong(sessionMatcher.group(1));
        Set<String> uniqueExercises = new HashSet<>();
        Matcher exerciseMatcher = Pattern.compile("\\\"exerciseId\\\":\\\"([^\\\"]+)\\\"").matcher(startBody);
        while (exerciseMatcher.find()) {
            String exerciseId = exerciseMatcher.group(1);
            uniqueExercises.add(exerciseId);
        }
        assertEquals(18, uniqueExercises.size());

        String completeBody = "{\"answers\":[" + uniqueExercises.stream()
                .map(exerciseId -> "{\"exerciseId\":\"" + exerciseId + "\",\"answer\":\"\"}")
                .reduce((left, right) -> left + "," + right)
                .orElse("") + "]}";
        mockMvc.perform(post("/api/diagnostics/{sessionId}/complete", sessionId)
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(completeBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId))
                .andExpect(jsonPath("$.questionCount").value(18))
                .andExpect(jsonPath("$.correctAnswers").value(0))
                .andExpect(jsonPath("$.summary").isNotEmpty())
                .andExpect(jsonPath("$.firstStepLessonId").isNotEmpty())
                .andExpect(jsonPath("$.topicResults.length()").value(8))
                .andExpect(jsonPath("$.topicResults[0].status").value("LEARN"))
                .andExpect(jsonPath("$.answerReview.length()").value(18));

        mockMvc.perform(get("/api/diagnostics/latest").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId))
                .andExpect(jsonPath("$.summary").isNotEmpty());

        mockMvc.perform(get("/api/mistake-notebook?status=ACTIVE").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeCount").value(18))
                .andExpect(jsonPath("$.entries.length()").value(18))
                .andExpect(jsonPath("$.entries[0].source").value("DIAGNOSTIC"));
    }

    private void registerUser() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "diagnoza@example.pl",
                                  "nickname": "diagnoza_uczen",
                                  "password": "Bezpieczne123!!",
                                  "gradeNumber": 4
                                }
                                """))
                .andExpect(status().isCreated());
    }
}
