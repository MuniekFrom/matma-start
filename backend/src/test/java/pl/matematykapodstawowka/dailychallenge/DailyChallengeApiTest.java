package pl.matematykapodstawowka.dailychallenge;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseQualityStatus;
import tools.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DailyChallengeApiTest {
    private static final String ENDPOINT = "/api/progress/daily-challenge";
    @Autowired WebApplicationContext context;
    @Autowired DailyChallengeService service;
    @Autowired DailyChallengeRepository challenges;
    @Autowired ExerciseRepository exercises;
    @Autowired UserAccountRepository users;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    @MockitoBean(name = "dailyChallengeClock") Clock clock;
    private static final java.util.concurrent.atomic.AtomicInteger clientIp = new java.util.concurrent.atomic.AtomicInteger(1);
    MockMvc mvc;
    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(SecurityMockMvcConfigurers.springSecurity()).build();
        time("2026-09-15T12:00:00Z");
    }
    private void time(String instant) {
        when(clock.withZone(ZoneId.of("Europe/Warsaw"))).thenReturn(Clock.fixed(Instant.parse(instant), ZoneId.of("Europe/Warsaw")));
    }
    private MockHttpSession account(int grade) throws Exception {
        String name = "daily" + UUID.randomUUID().toString().replace("-", "").substring(0, 15);
        mvc.perform(post("/api/auth/register").with(req -> { req.setRemoteAddr("198.51.100." + clientIp.getAndIncrement()); return req; }).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", name+"@example.test", "nickname", name,
                        "password", "Bezpieczne123!!", "gradeNumber", grade)))).andExpect(status().isCreated());
        return (MockHttpSession) mvc.perform(post("/api/auth/login").with(csrf())
                .param("identifier", name).param("password", "Bezpieczne123!!"))
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }
    private Authentication auth(MockHttpSession session) {
        return ((SecurityContext)session.getAttribute("SPRING_SECURITY_CONTEXT")).getAuthentication();
    }
    private String answer(DailyChallengeResponse today) {
        return exercises.findById(today.task().exerciseId()).orElseThrow().getAcceptedAnswers().iterator().next();
    }
    private DailyChallengeRequest request(DailyChallengeResponse today, String answer) {
        return new DailyChallengeRequest(today.date(), today.task().exerciseId(), answer, false);
    }
    @ParameterizedTest @ValueSource(ints = {1,2,3,4,5,6,7,8})
    void selectsStablePublishedTaskInEveryGrade(int grade) throws Exception {
        var authentication = auth(account(grade));
        var first = service.today(authentication);
        assertNotNull(first.task());
        assertEquals(grade, first.gradeNumber());
        var exercise = exercises.findById(first.task().exerciseId()).orElseThrow();
        assertEquals(grade, exercise.getTopic().getGradeNumber());
        assertTrue(exercise.isPublished());
        assertEquals(first, service.today(authentication));
        assertNull(first.explanation());
        assertFalse(first.completed());
        assertTrue(service.submit(authentication, request(first, answer(first))).correct());
    }
    @Test void requiresLoginCsrfAndValidPayload() throws Exception {
        mvc.perform(get(ENDPOINT)).andExpect(status().isUnauthorized());
        var session = account(4);
        var today = service.today(auth(session));
        mvc.perform(post(ENDPOINT).session(session).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request(today, "1")))).andExpect(status().isForbidden());
        mvc.perform(post(ENDPOINT).session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request(today, " ")))).andExpect(status().isBadRequest());
    }
    @Test void wrongAnswerCanBeCorrectedAndRepeatedSuccessCountsOnlyOnce() throws Exception {
        var session = account(4); var authentication = auth(session);
        var today = service.today(authentication);
        mvc.perform(post(ENDPOINT).session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request(today, "niepoprawna-odpowiedz"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.correct").value(false))
                .andExpect(jsonPath("$.challenge.currentStreak").value(0))
                .andExpect(jsonPath("$.challenge.completed").value(false))
                .andExpect(jsonPath("$.challenge.explanation").isEmpty());
        var correct = request(today, answer(today));
        for (int i = 0; i < 2; i++) mvc.perform(post(ENDPOINT).session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(correct)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.challenge.completed").value(true))
                .andExpect(jsonPath("$.challenge.currentStreak").value(1));
        Long id = users.findBySecurityPrincipal(authentication.getName()).orElseThrow().getId();
        assertEquals(2, challenges.findByUser_IdAndChallengeDate(id, today.date()).orElseThrow().getAttempts());
        mvc.perform(get(ENDPOINT).session(session)).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.completed").value(true));
    }
    @Test void rotatesAtPolishMidnightAndRejectsOldOrForgedTask() throws Exception {
        var session = account(3); var authentication = auth(session);
        time("2026-09-15T21:59:59Z");
        var first = service.today(authentication);
        service.submit(authentication, request(first, answer(first)));
        time("2026-09-15T22:00:00Z");
        var second = service.today(authentication);
        assertEquals(LocalDate.of(2026,9,16), second.date());
        assertNotEquals(first.task().exerciseId(), second.task().exerciseId());
        assertEquals(1, second.currentStreak());
        for (var stale : List.of(request(first, answer(first)),
                new DailyChallengeRequest(second.date(), first.task().exerciseId(), "1", false))) {
            mvc.perform(post(ENDPOINT).session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(stale))).andExpect(status().isConflict());
        }
        assertEquals(2, service.submit(authentication, request(second, answer(second))).challenge().currentStreak());
        time("2026-09-18T12:00:00Z");
        var afterGap = service.today(authentication);
        assertEquals(0, afterGap.currentStreak());
        assertEquals(2, afterGap.bestStreak());
        assertEquals(1, service.submit(authentication, request(afterGap, answer(afterGap))).challenge().currentStreak());
    }
    @Test void gradeChangeUsesNewGradeButNeverGrantsSecondCompletion() throws Exception {
        var authentication = auth(account(2));
        var first = service.today(authentication);
        var user = users.findBySecurityPrincipal(authentication.getName()).orElseThrow();
        user.updateProfile(user.getNickname(), 5); users.saveAndFlush(user);
        var changed = service.today(authentication);
        assertEquals(5, changed.gradeNumber());
        assertNotEquals(first.task().exerciseId(), changed.task().exerciseId());
        service.submit(authentication, request(changed, answer(changed)));
        user.updateProfile(user.getNickname(), 7); users.saveAndFlush(user);
        assertEquals(changed.task(), service.today(authentication).task());
        assertEquals(1, service.today(authentication).currentStreak());
        time("2026-09-16T12:00:00Z");
        assertEquals(7, service.today(authentication).gradeNumber());
    }
    @Test void replacesWithdrawnTaskAndKeepsAccountsIndependent() throws Exception {
        var firstUser = auth(account(4)); var secondUser = auth(account(4));
        var first = service.today(firstUser);
        var exercise = exercises.findById(first.task().exerciseId()).orElseThrow();
        exercise.updateContent(exercise.getExerciseType(), exercise.getInstruction(), exercise.getQuestion(),
                exercise.getDifficulty(), exercise.getHint(), exercise.getAcceptedAnswers(), exercise.getExplanation(), ExerciseQualityStatus.DRAFT);
        exercises.saveAndFlush(exercise);
        var replacement = service.today(firstUser);
        assertNotEquals(first.task().exerciseId(), replacement.task().exerciseId());
        service.submit(firstUser, request(replacement, answer(replacement)));
        assertFalse(service.today(secondUser).completed());
        assertEquals(0, service.today(secondUser).currentStreak());
    }
    @Test void nextRefreshRespectsDaylightSavingTime() throws Exception {
        var authentication = auth(account(4));
        time("2026-03-28T23:00:00Z");
        assertEquals(Instant.parse("2026-03-29T22:00:00Z"), service.today(authentication).nextRefreshAt());
        time("2026-10-24T22:00:00Z");
        assertEquals(Instant.parse("2026-10-25T23:00:00Z"), service.today(authentication).nextRefreshAt());
    }
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentRequestsCreateAndCompleteOnlyOneTask() throws Exception {
        var authentication = auth(account(6));
        Long userId = users.findBySecurityPrincipal(authentication.getName()).orElseThrow().getId();
        try (var executor = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            Callable<DailyChallengeResponse> getTask = () -> { start.await(); return service.today(authentication); };
            var a = executor.submit(getTask); var b = executor.submit(getTask); start.countDown();
            var first = a.get(30, TimeUnit.SECONDS);
            assertEquals(first.task(), b.get(30, TimeUnit.SECONDS).task());
            String correct = jdbc.queryForObject("SELECT answer FROM exercise_accepted_answers WHERE exercise_id = ? LIMIT 1", String.class, first.task().exerciseId());
            var submitStart = new CountDownLatch(1);
            Callable<DailyChallengeService.Submission> submit = () -> { submitStart.await(); return service.submit(authentication, request(first, correct)); };
            var c = executor.submit(submit); var d = executor.submit(submit); submitStart.countDown();
            assertEquals(1, c.get(30, TimeUnit.SECONDS).challenge().currentStreak());
            assertEquals(1, d.get(30, TimeUnit.SECONDS).challenge().currentStreak());
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM daily_challenges WHERE user_id = ?", Integer.class, userId));
            assertEquals(1, jdbc.queryForObject("SELECT attempts FROM daily_challenges WHERE user_id = ?", Integer.class, userId));
        } finally {
            jdbc.update("DELETE FROM app_users WHERE id = ?", userId);
        }
    }
}
