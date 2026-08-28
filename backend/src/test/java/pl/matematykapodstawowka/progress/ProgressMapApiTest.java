package pl.matematykapodstawowka.progress;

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
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.support.LearningTestSupport;

import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ProgressMapApiTest {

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
    void shouldBuildProgressMapForEveryGradeAndUpdateLessonStatus() throws Exception {
        mockMvc.perform(get("/api/progress/map").param("gradeNumber", "4"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "mapa@example.pl",
                                  "nickname": "mapa_uczen",
                                  "password": "Bezpieczne123!!",
                                  "gradeNumber": 4
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "mapa_uczen")
                        .param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(get("/api/progress/map")
                        .session(session)
                        .param("gradeNumber", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradeNumber").value(4))
                .andExpect(jsonPath("$.progressPercent").value(0))
                .andExpect(jsonPath("$.completedLessons").value(0))
                .andExpect(jsonPath("$.totalLessons").isNumber())
                .andExpect(jsonPath("$.topics").isNotEmpty())
                .andExpect(jsonPath("$.topics[0].lessons").isNotEmpty())
                .andExpect(jsonPath("$.topics[*].lessons[*].status").value(hasItem("NOT_STARTED")))
                .andExpect(jsonPath("$.recommendedLessonId").isNotEmpty());

        int exerciseCount = LearningTestSupport.solveLessonCorrectly(
                mockMvc, session, exerciseRepository, "l4-fractions-basics", "ADAPTIVE"
        );
        List<String> exerciseIds = exerciseRepository
                .findByLesson_IdAndExerciseTypeOrderBySortOrderAsc("l4-fractions-basics", ExerciseType.PRACTICE)
                .stream()
                .filter(exercise -> exercise.isPublished())
                .limit(10)
                .map(exercise -> "\"" + exercise.getId() + "\"")
                .toList();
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
                                  "reviewAnswers": 0,
                                  "exerciseIds": [%s]
                                }
                                """.formatted(
                                        exerciseCount,
                                        exerciseCount,
                                        exerciseCount,
                                        String.join(",", exerciseIds)
                                )))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/progress/map")
                        .session(session)
                        .param("gradeNumber", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedLessons").value(1))
                .andExpect(jsonPath("$.masteredLessons").value(1))
                .andExpect(jsonPath("$.topics[*].lessons[?(@.lessonId == 'l4-fractions-basics')].status")
                        .value(hasItem("MASTERED")))
                .andExpect(jsonPath("$.topics[*].lessons[?(@.lessonId == 'l4-fractions-basics')].bestScorePercent")
                        .value(hasItem(100)));

        mockMvc.perform(get("/api/progress/map")
                        .session(session)
                        .param("gradeNumber", "8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradeNumber").value(8))
                .andExpect(jsonPath("$.topics").isNotEmpty());
    }
}
