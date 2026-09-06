package pl.matematykapodstawowka.account;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitRepository;
import pl.matematykapodstawowka.support.LearningTestSupport;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AccountApiTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ExerciseRepository exerciseRepository;

    @Autowired
    private RequestRateLimitRepository requestRateLimitRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        clearRateLimitsInSeparateTransaction();
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    private void clearRateLimitsInSeparateTransaction() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transaction.executeWithoutResult(status -> requestRateLimitRepository.deleteAll());
    }

    @Test
    void shouldRegisterUserWithHashedPasswordAndRejectDuplicateEmail() throws Exception {
        String request = """
                {
                  "email": "uczen1@example.pl",
                  "nickname": "uczen_test_1",
                  "password": "Bezpieczne123!!",
                  "gradeNumber": 4
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("uczen1@example.pl"))
                .andExpect(jsonPath("$.nickname").value("uczen_test_1"))
                .andExpect(jsonPath("$.gradeNumber").value(4))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        UserAccountEntity savedUser = userAccountRepository.findByEmailIgnoreCase("uczen1@example.pl")
                .orElseThrow();
        assertNotEquals("Bezpieczne123!!", savedUser.getPasswordHash());
        assertTrue(passwordEncoder.matches("Bezpieczne123!!", savedUser.getPasswordHash()));

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void shouldRejectPasswordShorterThanTwelveCharacters() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "short-password@example.pl",
                                  "nickname": "short_password",
                                  "password": "Krotkie12!",
                                  "gradeNumber": 4
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        assertTrue(userAccountRepository.findByEmailIgnoreCase("short-password@example.pl").isEmpty());
    }

    @Test
    void shouldAllowResumePutRequestFromLocalFrontend() throws Exception {
        mockMvc.perform(options("/api/progress/resume/lessons/example")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "PUT"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("PUT")));
    }

    @Test
    void shouldInvalidateAuthenticatedSessionOnLogout() throws Exception {
        registerSecondUser();

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "uczen_test_2")
                        .param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(post("/api/auth/logout")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false));

        assertTrue(session.isInvalid());
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldLoginUpdateGradeAndSaveLearningProgress() throws Exception {
        registerSecondUser();

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "uczen_test_2")
                        .param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("uczen2@example.pl"))
                .andExpect(jsonPath("$.gradeNumber").value(5));

        mockMvc.perform(patch("/api/profile")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nickname": "nowy_nick",
                                  "gradeNumber": 6
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("nowy_nick"))
                .andExpect(jsonPath("$.gradeNumber").value(6));

        mockMvc.perform(post("/api/exercises/e7-eq-4/check")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "answer": "6",
                                  "attemptNumber": 1,
                                  "hintUsed": false,
                                  "solutionRevealed": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true));

        String resumeExerciseId = exerciseRepository
                .findByLesson_IdAndExerciseTypeOrderBySortOrderAsc("l4-fractions-basics", ExerciseType.PRACTICE)
                .getFirst()
                .getId();

        mockMvc.perform(put("/api/progress/resume/lessons/l4-fractions-basics")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "exerciseId": "%s",
                                  "exerciseNumber": 2,
                                  "totalExercises": 8,
                                  "difficultyMode": "ADAPTIVE"
                                }
                                """.formatted(resumeExerciseId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lessonId").value("l4-fractions-basics"))
                .andExpect(jsonPath("$.exerciseId").value(resumeExerciseId))
                .andExpect(jsonPath("$.exerciseNumber").value(2));

        mockMvc.perform(get("/api/progress/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resume.lessonId").value("l4-fractions-basics"))
                .andExpect(jsonPath("$.streak.currentStreak").value(1))
                .andExpect(jsonPath("$.streak.activeToday").value(true))
                .andExpect(jsonPath("$.streak.todayExerciseAttempts").value(1))
                .andExpect(jsonPath("$.streak.recentDays.length()").value(14));

        int lessonExerciseCount = LearningTestSupport.solveLessonCorrectly(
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
                                """.formatted(lessonExerciseCount, lessonExerciseCount, lessonExerciseCount)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lessonId").value("l4-fractions-basics"))
                .andExpect(jsonPath("$.bestScorePercent").value(100))
                .andExpect(jsonPath("$.reward.pointsAwarded").value(100));

        int testExerciseCount = LearningTestSupport.solveTopicTestCorrectly(
                mockMvc, session, exerciseRepository, "g4-fractions"
        );
        mockMvc.perform(post("/api/progress/topics/g4-fractions/complete")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "totalExercises": %d,
                                  "correctAnswers": %d
                                }
                                """.formatted(testExerciseCount, testExerciseCount)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.medal").value("GOLD"))
                .andExpect(jsonPath("$.bestScorePercent").value(100))
                .andExpect(jsonPath("$.reward.pointsAwarded").value(240));

        mockMvc.perform(get("/api/progress/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.nickname").value("nowy_nick"))
                .andExpect(jsonPath("$.user.gradeNumber").value(6))
                .andExpect(jsonPath("$.completedLessons").value(1))
                .andExpect(jsonPath("$.exerciseAttempts").value(1 + lessonExerciseCount + testExerciseCount))
                .andExpect(jsonPath("$.correctAttempts").value(1 + lessonExerciseCount + testExerciseCount))
                .andExpect(jsonPath("$.completedTests").value(1))
                .andExpect(jsonPath("$.goldMedals").value(1))
                .andExpect(jsonPath("$.resume").doesNotExist())
                .andExpect(jsonPath("$.streak.currentStreak").value(1))
                .andExpect(jsonPath("$.streak.activeToday").value(true))
                .andExpect(jsonPath("$.streak.todayExerciseAttempts").value(1 + lessonExerciseCount + testExerciseCount))
                .andExpect(jsonPath("$.topicMastery").isArray())
                .andExpect(jsonPath("$.topicMastery[0].gradeNumber").value(6))
                .andExpect(jsonPath("$.topicMastery[0].status").value("NOT_STARTED"));

        mockMvc.perform(get("/api/points").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPoints").isNumber())
                .andExpect(jsonPath("$.level").isNumber())
                .andExpect(jsonPath("$.history").isNotEmpty());

        mockMvc.perform(patch("/api/profile/password")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "błędne-hasło",
                                  "newPassword": "NoweBezpieczneHaslo123!"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));

        mockMvc.perform(patch("/api/profile/password")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "Bezpieczne123!!",
                                  "newPassword": "NoweBezpieczneHaslo123!"
                                }
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("identifier", "nowy_nick")
                        .param("password", "NoweBezpieczneHaslo123!"))
                .andExpect(status().isOk());
    }

    private void registerSecondUser() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "uczen2@example.pl",
                                  "nickname": "uczen_test_2",
                                  "password": "Bezpieczne123!!",
                                  "gradeNumber": 5
                                }
                                """))
                .andExpect(status().isCreated());
    }
}
