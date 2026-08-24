package pl.matematykapodstawowka.points;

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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class PointsApiTest {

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
    void shouldAwardVerifiedPointsOnlyOnceAndRejectForgedCompletion() throws Exception {
        mockMvc.perform(get("/api/points"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "punkty@example.pl",
                                  "nickname": "punktowy_uczen",
                                  "password": "Bezpieczne123!!",
                                  "gradeNumber": 7
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "punktowy_uczen")
                        .param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        String correctAnswer = """
                {
                  "answer": "6",
                  "attemptNumber": 1,
                  "hintUsed": false,
                  "solutionRevealed": false
                }
                """;

        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(post("/api/exercises/e7-eq-4/check")
                            .session(session)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(correctAnswer))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.correct").value(true));
        }

        mockMvc.perform(get("/api/points").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPoints").value(30))
                .andExpect(jsonPath("$.level").value(1))
                .andExpect(jsonPath("$.sources[?(@.type == 'EXERCISE_CORRECT')].points").value(10))
                .andExpect(jsonPath("$.sources[?(@.type == 'DAILY_STUDY')].points").value(20))
                .andExpect(jsonPath("$.history.length()").value(2));

        mockMvc.perform(post("/api/progress/lessons/l4-fractions-basics/complete")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "difficultyMode": "ADAPTIVE",
                                  "totalExercises": 1,
                                  "correctAnswers": 1,
                                  "firstTryAnswers": 1,
                                  "assistedAnswers": 0,
                                  "reviewAnswers": 0
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/points").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPoints").value(30));
    }
}
