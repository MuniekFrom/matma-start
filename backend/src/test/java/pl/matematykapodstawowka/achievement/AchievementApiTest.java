package pl.matematykapodstawowka.achievement;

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
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.support.LearningTestSupport;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AchievementApiTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private ExerciseRepository exerciseRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void shouldCalculateAllMedalsAndPersistOnlyEarnedShowcaseChoices() throws Exception {
        mockMvc.perform(get("/api/achievements"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "medale@example.pl",
                                  "nickname": "medalowy_uczen",
                                  "password": "Bezpieczne123!!",
                                  "gradeNumber": 4
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "medalowy_uczen")
                        .param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(get("/api/achievements").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(24))
                .andExpect(jsonPath("$.earnedCount").value(0))
                .andExpect(jsonPath("$.selectionLimit").value(3))
                .andExpect(jsonPath("$.achievements[*].tier").value(hasItem("DIAMOND")));

        int exerciseCount = LearningTestSupport.solveLessonCorrectly(
                mockMvc, session, exerciseRepository, "l4-fractions-basics", "ADAPTIVE"
        );
        mockMvc.perform(post("/api/progress/lessons/l4-fractions-basics/complete")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "difficultyMode": "ADAPTIVE",
                                  "totalExercises": %d,
                                  "correctAnswers": %d,
                                  "firstTryAnswers": %d,
                                  "assistedAnswers": 0,
                                  "reviewAnswers": 0
                                }
                                """.formatted(exerciseCount, exerciseCount, exerciseCount)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/achievements").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.earnedCount").value(2))
                .andExpect(jsonPath("$.achievements[0].id").value("LESSONS_1"))
                .andExpect(jsonPath("$.achievements[0].earned").value(true))
                .andExpect(jsonPath("$.achievements[4].id").value("ANSWERS_1"))
                .andExpect(jsonPath("$.achievements[4].earned").value(true));

        mockMvc.perform(put("/api/achievements/showcase")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"achievementIds\":[\"LESSONS_1\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selectedCount").value(1))
                .andExpect(jsonPath("$.achievements[0].selected").value(true));

        mockMvc.perform(put("/api/achievements/showcase")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"achievementIds\":[\"LESSONS_4\"]}"))
                .andExpect(status().isBadRequest());
    }
}
