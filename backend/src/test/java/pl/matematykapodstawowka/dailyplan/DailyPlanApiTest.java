package pl.matematykapodstawowka.dailyplan;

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
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.review.persistence.SpacedRepetitionStateEntity;
import pl.matematykapodstawowka.review.persistence.SpacedRepetitionStateRepository;

import java.time.LocalDate;
import java.time.ZoneId;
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
class DailyPlanApiTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private SpacedRepetitionStateRepository spacedRepetitionStateRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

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
    void shouldCreateStableDailyPlanAndMarkAttemptedTask() throws Exception {
        mockMvc.perform(get("/api/progress/today"))
                .andExpect(status().isUnauthorized());

        registerUser();
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "plan_uczen")
                        .param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        MvcResult firstPlan = mockMvc.perform(get("/api/progress/today").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradeNumber").value(4))
                .andExpect(jsonPath("$.requiresGrade").value(false))
                .andExpect(jsonPath("$.totalTasks").value(8))
                .andExpect(jsonPath("$.completedTasks").value(0))
                .andExpect(jsonPath("$.estimatedMinutes").value(24))
                .andExpect(jsonPath("$.tasks.length()").value(8))
                .andExpect(jsonPath("$.tasks[0].lessonId").isNotEmpty())
                .andExpect(jsonPath("$.tasks[0].reason").isNotEmpty())
                .andReturn();

        String firstBody = firstPlan.getResponse().getContentAsString();
        MvcResult secondPlan = mockMvc.perform(get("/api/progress/today").session(session))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(firstBody, secondPlan.getResponse().getContentAsString());

        Matcher exerciseMatcher = Pattern.compile("\\\"exerciseId\\\":\\\"([^\\\"]+)\\\"").matcher(firstBody);
        Set<String> exerciseIds = new HashSet<>();
        while (exerciseMatcher.find()) exerciseIds.add(exerciseMatcher.group(1));
        assertEquals(8, exerciseIds.size());
        String firstExerciseId = exerciseIds.iterator().next();

        mockMvc.perform(post("/api/exercises/{exerciseId}/check", firstExerciseId)
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"999999\",\"attemptNumber\":1}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/progress/today").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedTasks").value(1));

        SpacedRepetitionStateEntity review = spacedRepetitionStateRepository.findAll().stream()
                .filter(state -> state.getExerciseId().equals(firstExerciseId))
                .findFirst()
                .orElseThrow();
        assertEquals(1, review.getIntervalDays());
        assertEquals(LocalDate.now(ZoneId.of("Europe/Warsaw")).plusDays(1), review.getNextReviewOn());
    }

    @Test
    void shouldPutDueSpacedReviewAtTheBeginningOfNewPlan() throws Exception {
        registerUser();
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "plan_uczen")
                        .param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        var user = userAccountRepository.findByEmailIgnoreCase("plan@example.pl").orElseThrow();
        ExerciseEntity exercise = exerciseRepository.findAll().stream()
                .filter(item -> item.getExerciseType() == ExerciseType.PRACTICE)
                .filter(item -> item.getLessonId() != null)
                .filter(item -> item.getTopic().getGradeNumber() == 4)
                .findFirst()
                .orElseThrow();
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Warsaw"));
        spacedRepetitionStateRepository.save(
                new SpacedRepetitionStateEntity(user, exercise, true, today.minusDays(1))
        );

        mockMvc.perform(get("/api/progress/today").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks[0].exerciseId").value(exercise.getId()))
                .andExpect(jsonPath("$.tasks[0].source").value("SPACED_REVIEW"))
                .andExpect(jsonPath("$.tasks[0].reviewIntervalDays").value(1))
                .andExpect(jsonPath("$.tasks[0].nextReviewDate").value(today.toString()));
    }

    private void registerUser() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "plan@example.pl",
                                  "nickname": "plan_uczen",
                                  "password": "Bezpieczne123!!",
                                  "gradeNumber": 4
                                }
                                """))
                .andExpect(status().isCreated());
    }
}
