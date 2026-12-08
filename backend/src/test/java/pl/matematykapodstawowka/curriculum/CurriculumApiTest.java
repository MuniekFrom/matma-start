package pl.matematykapodstawowka.curriculum;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class CurriculumApiTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private CurriculumService curriculumService;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private ExerciseRepository exerciseRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext).build();
    }

    @Test
    void shouldReturnCompleteGradeOneCurriculum() throws Exception {
        mockMvc.perform(get("/api/grades/1/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(9))
                .andExpect(jsonPath("$[0].id").value("g1-numbers-20"))
                .andExpect(jsonPath("$[0].gradeNumber").value(1))
                .andExpect(jsonPath("$[0].title").value("Liczby od 0 do 20"))
                .andExpect(jsonPath("$[0].lessonCount").value(4))
                .andExpect(jsonPath("$[0].exerciseCount").value(8))
                .andExpect(jsonPath("$[8].id").value("g1-data-patterns"));
    }

    @Test
    void shouldReturnThreeWorkedExamplesForGradeOneLesson() throws Exception {
        mockMvc.perform(get("/api/lessons/l1-addition-meaning"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.examples.length()").value(3))
                .andExpect(jsonPath("$.examples[0]").isNotEmpty());
    }

    @Test
    void shouldProvideEightExercisesInEveryGradeOneTopic() {
        curriculumService.getTopicsForGrade(1).forEach(topic ->
                assertTrue(
                        curriculumService.getExercisesForTopic(topic.id()).size() >= 8,
                        () -> "Za mało zadań w dziale klasy 1: " + topic.id()
                )
        );
    }

    @Test
    void shouldReturnCompleteGradeTwoCurriculum() throws Exception {
        mockMvc.perform(get("/api/grades/2/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(9))
                .andExpect(jsonPath("$[0].id").value("g2-numbers-100"))
                .andExpect(jsonPath("$[0].lessonCount").value(4))
                .andExpect(jsonPath("$[0].exerciseCount").value(8))
                .andExpect(jsonPath("$[8].id").value("g2-data-patterns"));
    }

    @Test
    void shouldReturnThreeWorkedExamplesForGradeTwoLesson() throws Exception {
        mockMvc.perform(get("/api/lessons/l2-half"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.examples.length()").value(3))
                .andExpect(jsonPath("$.examples[0]").isNotEmpty());
    }

    @Test
    void shouldProvideEightExercisesInEveryGradeTwoTopic() {
        curriculumService.getTopicsForGrade(2).forEach(topic ->
                assertTrue(
                        curriculumService.getExercisesForTopic(topic.id()).size() >= 8,
                        () -> "Za mało zadań w dziale klasy 2: " + topic.id()
                )
        );
    }

    @Test
    void shouldReturnCompleteGradeThreeCurriculum() throws Exception {
        mockMvc.perform(get("/api/grades/3/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(9))
                .andExpect(jsonPath("$[0].id").value("g3-numbers-1000"))
                .andExpect(jsonPath("$[0].lessonCount").value(4))
                .andExpect(jsonPath("$[0].exerciseCount").value(8))
                .andExpect(jsonPath("$[8].id").value("g3-data-patterns"));
    }

    @Test
    void shouldReturnThreeWorkedExamplesForGradeThreeLesson() throws Exception {
        mockMvc.perform(get("/api/lessons/l3-fraction-whole-parts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.examples.length()").value(3))
                .andExpect(jsonPath("$.examples[0]").isNotEmpty());
    }

    @Test
    void shouldProvideEightExercisesInEveryGradeThreeTopic() {
        curriculumService.getTopicsForGrade(3).forEach(topic ->
                assertTrue(
                        curriculumService.getExercisesForTopic(topic.id()).size() >= 8,
                        () -> "Za mało zadań w dziale klasy 3: " + topic.id()
                )
        );
    }

    @Test
    void shouldReturnEightLargeTopicsForGradeFour() throws Exception {
        mockMvc.perform(get("/api/grades/4/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].id").value("g4-numbers-operations"))
                .andExpect(jsonPath("$[0].title").value("Liczby i działania"))
                .andExpect(jsonPath("$[0].lessonCount").value(4))
                .andExpect(jsonPath("$[0].exerciseCount").value(5))
                .andExpect(jsonPath("$[7].id").value("g4-solids"));
    }

    @Test
    void shouldReturnCompleteGradeFiveCurriculum() throws Exception {
        mockMvc.perform(get("/api/grades/5/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].id").value("g5-numbers-operations"))
                .andExpect(jsonPath("$[0].lessonCount").value(5))
                .andExpect(jsonPath("$[0].exerciseCount").value(8))
                .andExpect(jsonPath("$[7].id").value("g5-volume"));
    }

    @Test
    void shouldReturnThreeWorkedExamplesForGradeFiveLesson() throws Exception {
        mockMvc.perform(get("/api/lessons/l5-add-sub-fractions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.examples.length()").value(3))
                .andExpect(jsonPath("$.examples[0]").isNotEmpty());
    }

    @Test
    void shouldProvideEightExercisesInEveryGradeFiveTopic() {
        curriculumService.getTopicsForGrade(5).forEach(topic ->
                assertTrue(
                        curriculumService.getExercisesForTopic(topic.id()).size() >= 8,
                        () -> "Za mało zadań w dziale klasy 5: " + topic.id()
                )
        );
    }

    @Test
    void shouldReturnCompleteGradeSixCurriculum() throws Exception {
        mockMvc.perform(get("/api/grades/6/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(9))
                .andExpect(jsonPath("$[0].id").value("g6-numbers-fractions"))
                .andExpect(jsonPath("$[0].lessonCount").value(4))
                .andExpect(jsonPath("$[0].exerciseCount").value(8))
                .andExpect(jsonPath("$[8].id").value("g6-solids"));
    }

    @Test
    void shouldReturnThreeWorkedExamplesForGradeSixLesson() throws Exception {
        mockMvc.perform(get("/api/lessons/l6-solve-equations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.examples.length()").value(3))
                .andExpect(jsonPath("$.examples[2]").isNotEmpty());
    }

    @Test
    void shouldProvideEightExercisesInEveryGradeSixTopic() {
        curriculumService.getTopicsForGrade(6).forEach(topic ->
                assertTrue(
                        curriculumService.getExercisesForTopic(topic.id()).size() >= 8,
                        () -> "Za mało zadań w dziale klasy 6: " + topic.id()
                )
        );
    }

    @Test
    void shouldReturnCompleteGradeSevenCurriculum() throws Exception {
        mockMvc.perform(get("/api/grades/7/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].id").value("g7-numbers-operations"))
                .andExpect(jsonPath("$[0].lessonCount").value(5))
                .andExpect(jsonPath("$[0].exerciseCount").value(8))
                .andExpect(jsonPath("$[7].id").value("g7-statistics"));
    }

    @Test
    void shouldReturnThreeWorkedExamplesForGradeSevenLesson() throws Exception {
        mockMvc.perform(get("/api/lessons/l7-equations-both-sides"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.examples.length()").value(3));
    }

    @Test
    void shouldProvideEightExercisesInEveryGradeSevenTopic() {
        curriculumService.getTopicsForGrade(7).forEach(topic ->
                assertTrue(
                        curriculumService.getExercisesForTopic(topic.id()).size() >= 8,
                        () -> "Za mało zadań w dziale klasy 7: " + topic.id()
                )
        );
    }

    @Test
    void shouldMarkFractionExerciseWithFractionAnswerType() throws Exception {
        mockMvc.perform(get("/api/topics/g5-common-fractions/exercises"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].answerType").value("FRACTION"));
    }

    @Test
    void shouldAcceptEquivalentFractionAnswer() throws Exception {
        mockMvc.perform(post("/api/exercises/e5-frac-5/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"14/20\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true));
    }

    @Test
    void shouldReturnCompleteGradeEightCurriculum() throws Exception {
        mockMvc.perform(get("/api/grades/8/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].id").value("g8-numbers-operations"))
                .andExpect(jsonPath("$[0].lessonCount").value(5))
                .andExpect(jsonPath("$[0].exerciseCount").value(8))
                .andExpect(jsonPath("$[7].id").value("g8-probability"));
    }

    @Test
    void shouldReturnThreeWorkedExamplesForGradeEightLesson() throws Exception {
        mockMvc.perform(get("/api/lessons/l8-pythagorean-theorem-full"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.examples.length()").value(3));
    }

    @Test
    void shouldProvideEightExercisesInEveryGradeEightTopic() {
        curriculumService.getTopicsForGrade(8).forEach(topic ->
                assertTrue(
                        curriculumService.getExercisesForTopic(topic.id()).size() >= 8,
                        () -> "Za mało zadań w dziale klasy 8: " + topic.id()
                )
        );
    }

    @Test
    void shouldReturnTopicDetails() throws Exception {
        mockMvc.perform(get("/api/topics/g4-fractions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("g4-fractions"))
                .andExpect(jsonPath("$.gradeNumber").value(4))
                .andExpect(jsonPath("$.title").value("Ułamki zwykłe"));
    }

    @Test
    void shouldReturnLessonWithExplanationAndSteps() throws Exception {
        mockMvc.perform(get("/api/lessons/l4-fractions-basics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topicId").value("g4-fractions"))
                .andExpect(jsonPath("$.title").value("Czym jest ułamek?"))
                .andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.example").isNotEmpty());
    }

    @Test
    void shouldReturnLessonsForSelectedTopic() throws Exception {
        mockMvc.perform(get("/api/topics/g4-fractions/lessons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].id").value("l4-fractions-basics"));
    }

    @Test
    void shouldReturnExercisesWithoutCorrectAnswers() throws Exception {
        mockMvc.perform(get("/api/topics/g7-equations-full/exercises"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].id").value("e7-eq-1"))
                .andExpect(jsonPath("$[0].question").value("Czy x=4 spełnia równanie 3x+1=13?"))
                .andExpect(jsonPath("$[0].acceptedAnswers").doesNotExist());
    }

    @Test
    void shouldProvideAtLeastFiveExercisesInEveryAvailableTopic() {
        for (int gradeNumber = 1; gradeNumber <= 8; gradeNumber++) {
            var topics = curriculumService.getTopicsForGrade(gradeNumber);
            assertFalse(topics.isEmpty());
            topics.forEach(topic -> assertTrue(
                    curriculumService.getExercisesForTopic(topic.id()).size() >= 5,
                    () -> "Za mało zadań w dziale: " + topic.id()
            ));
        }
    }

    @Test
    void shouldProvideExamplesAndPracticeForEveryLessonInGradesOneToEight() {
        for (int gradeNumber = 1; gradeNumber <= 8; gradeNumber++) {
            curriculumService.getTopicsForGrade(gradeNumber).forEach(topic ->
                    curriculumService.getLessonsForTopic(topic.id()).forEach(lesson -> {
                        var exercises = curriculumService.getExercisesForLesson(lesson.id());
                        assertTrue(lesson.examples().size() >= 3, () -> "Za mało przykładów w lekcji: " + lesson.id());
                        assertFalse(lesson.prerequisites().isEmpty(), () -> "Brak wymaganych podstaw w lekcji: " + lesson.id());
                        assertFalse(lesson.conceptExplanation().isBlank(), () -> "Brak wyjaśnienia pojęcia w lekcji: " + lesson.id());
                        assertTrue(lesson.keyTerms().size() >= 3, () -> "Za mały słowniczek w lekcji: " + lesson.id());
                        assertFalse(lesson.realLifeContext().isBlank(), () -> "Brak zastosowania praktycznego w lekcji: " + lesson.id());
                        assertFalse(lesson.whyItWorks().isBlank(), () -> "Brak wyjaśnienia metody w lekcji: " + lesson.id());
                        assertFalse(lesson.quickCheck().question().isBlank(), () -> "Brak pytania kontrolnego w lekcji: " + lesson.id());
                        assertFalse(lesson.quickCheck().answer().isBlank(), () -> "Brak odpowiedzi kontrolnej w lekcji: " + lesson.id());
                        assertTrue(exercises.size() >= 8, () -> "Za mało ćwiczeń w lekcji: " + lesson.id());
                        assertTrue(
                                exercises.stream().map(exercise -> exercise.difficulty()).collect(java.util.stream.Collectors.toSet())
                                        .containsAll(java.util.Set.of("EASY", "MEDIUM", "HARD")),
                                () -> "Brak pełnej skali trudności w lekcji: " + lesson.id()
                        );
                        assertTrue(
                                exercises.stream().map(exercise -> exercise.question().toLowerCase()).distinct().count() == exercises.size(),
                                () -> "Powtarzające się ćwiczenia w lekcji: " + lesson.id()
                        );
                    })
            );
        }
    }

    @Test
    void shouldAcceptCorrectExerciseAnswer() throws Exception {
        mockMvc.perform(post("/api/exercises/e7-eq-4/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"6\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exerciseId").value("e7-eq-4"))
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.message").value("Brawo! Poprawna odpowiedź."));
    }

    @Test
    void shouldRejectIncorrectExerciseAnswer() throws Exception {
        mockMvc.perform(post("/api/exercises/e7-eq-4/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"5\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false))
                .andExpect(jsonPath("$.message").value("Spróbuj jeszcze raz."));
    }

    @Test
    void shouldValidateEmptyExerciseAnswer() throws Exception {
        mockMvc.perform(post("/api/exercises/e7-eq-4/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.answer").value("Odpowiedź nie może być pusta"));
    }

    @Test
    void shouldReturnJsonErrorWhenResourceDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/topics/nie-istnieje"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Nie znaleziono działu: nie-istnieje"))
                .andExpect(jsonPath("$.path").value("/api/topics/nie-istnieje"));
    }

    @Test
    void shouldReturnRichLessonContentAndPracticeCount() throws Exception {
        mockMvc.perform(get("/api/lessons/l4-fractions-basics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goal").isNotEmpty())
                .andExpect(jsonPath("$.remember").isNotEmpty())
                .andExpect(jsonPath("$.commonMistake").isNotEmpty())
                .andExpect(jsonPath("$.prerequisites.length()").value(2))
                .andExpect(jsonPath("$.conceptExplanation").isNotEmpty())
                .andExpect(jsonPath("$.keyTerms.length()").value(3))
                .andExpect(jsonPath("$.keyTerms[0].term").isNotEmpty())
                .andExpect(jsonPath("$.realLifeContext").isNotEmpty())
                .andExpect(jsonPath("$.whyItWorks").isNotEmpty())
                .andExpect(jsonPath("$.quickCheck.question").isNotEmpty())
                .andExpect(jsonPath("$.quickCheck.answer").isNotEmpty())
                .andExpect(jsonPath("$.examples.length()").value(3))
                .andExpect(jsonPath("$.exerciseCount").value(10));
    }

    @Test
    void shouldReturnPracticeExercisesForSingleLesson() throws Exception {
        mockMvc.perform(get("/api/lessons/l4-fractions-basics/exercises"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[0].lessonId").value("l4-fractions-basics"));
    }

    @Test
    void shouldReturnStableButDifferentAndStructurallyDiverseSessions() throws Exception {
        String endpoint = "/api/lessons/l4-fractions-basics/exercises";
        JsonNode first = objectMapper.readTree(mockMvc.perform(get(endpoint)
                        .param("mode", "ADAPTIVE")
                        .param("session", "session-a"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        JsonNode repeated = objectMapper.readTree(mockMvc.perform(get(endpoint)
                        .param("mode", "ADAPTIVE")
                        .param("session", "session-a"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        JsonNode different = objectMapper.readTree(mockMvc.perform(get(endpoint)
                        .param("mode", "ADAPTIVE")
                        .param("session", "session-b"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());

        assertEquals(10, first.size());
        assertEquals(first, repeated, "Odświeżenie nie może zmieniać trwającej sesji");
        assertFalse(first.equals(different), "Nowa sesja powinna otrzymać inny zestaw lub inną kolejność");
        first.forEach(node -> assertTrue(node.get("id").asText().startsWith("practice-v2-"),
                "Automatyczna sesja powinna korzystać z dopracowanego banku v2"));

        List<ExerciseEntity> selected = new java.util.ArrayList<>();
        first.forEach(node -> exerciseRepository.findById(node.get("id").asText()).ifPresent(selected::add));
        List<String> families = selected.stream().map(ExerciseSessionSelector::structureFamily).toList();
        assertTrue(families.stream().distinct().count() >= 8,
                "Pierwsza sesja powinna wykorzystać wszystkie dostępne konstrukcje przed ich powtórzeniem");
        assertTrue(families.stream().collect(java.util.stream.Collectors.groupingBy(
                        java.util.function.Function.identity(), java.util.stream.Collectors.counting()))
                        .values().stream().allMatch(count -> count <= 2),
                "Jedna konstrukcja nie powinna dominować w sesji");
        for (int index = 1; index < families.size(); index++) {
            assertFalse(families.get(index).equals(families.get(index - 1)),
                    "Dwa bezpośrednio kolejne zadania nie powinny mieć tej samej konstrukcji");
        }
    }

    @Test
    void shouldRespectSelectedDifficultyAndOpenExactDailyExercise() throws Exception {
        mockMvc.perform(get("/api/lessons/l4-fractions-basics/exercises")
                        .param("mode", "HARD")
                        .param("session", "hard-session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[*].difficulty", org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("HARD"))));

        String exerciseId = exerciseRepository
                .findByLesson_IdAndExerciseTypeOrderBySortOrderAsc("l4-fractions-basics", ExerciseType.PRACTICE)
                .stream().findFirst().orElseThrow().getId();
        mockMvc.perform(get("/api/lessons/l4-fractions-basics/exercises")
                        .param("mode", "ADAPTIVE")
                        .param("exerciseId", exerciseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(exerciseId));
    }

    @Test
    void shouldProvideLifeAndErrorFocusedExerciseSessions() throws Exception {
        String endpoint = "/api/lessons/l4-fractions-basics/exercises";
        JsonNode life = objectMapper.readTree(mockMvc.perform(get(endpoint)
                        .param("mode", "LIFE")
                        .param("session", "life-session"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        JsonNode errors = objectMapper.readTree(mockMvc.perform(get(endpoint)
                        .param("mode", "ERROR")
                        .param("session", "error-session"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());

        assertEquals(10, life.size());
        assertEquals(6, errors.size());
        Set<String> lifeReasoning = Set.of("MODEL", "UNITS", "MULTISTEP", "DATA");
        life.forEach(node -> assertTrue(exerciseRepository.findById(node.get("id").asText())
                .map(exercise -> lifeReasoning.contains(exercise.getReasoningKind())).orElse(false)));
        errors.forEach(node -> assertTrue(exerciseRepository.findById(node.get("id").asText())
                .map(exercise -> "ERROR".equals(exercise.getReasoningKind())).orElse(false)));
    }

    @Test
    @Transactional
    void shouldProvideLargeUniqueCompletePracticeBankForEveryLesson() {
        List<pl.matematykapodstawowka.curriculum.persistence.LessonEntity> lessons = lessonRepository.findAll().stream()
                .filter(lesson -> !lesson.isAdminManaged())
                .toList();
        assertEquals(294, lessons.size(), "Test banku powinien objąć wszystkie lekcje klas 1–8");

        long totalPublished = 0;
        for (var lesson : lessons) {
            List<ExerciseEntity> published = exerciseRepository
                    .findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(lesson.getId(), ExerciseType.PRACTICE)
                    .stream()
                    .filter(ExerciseEntity::isPublished)
                    .toList();
            List<ExerciseEntity> generated = published.stream()
                    .filter(exercise -> exercise.getStructureFamily() != null)
                    .toList();

            assertTrue(published.size() >= 40,
                    () -> "Za mało opublikowanych ćwiczeń w lekcji: " + lesson.getId());
            assertTrue(generated.size() >= 40,
                    () -> "Za mało nowych, różnorodnych ćwiczeń w lekcji: " + lesson.getId());
            assertEquals(published.size(), published.stream()
                            .map(ExerciseEntity::getQuestion)
                            .map(ExerciseSimilarity::exact)
                            .distinct().count(),
                    () -> "Powtórzona treść ćwiczenia w lekcji: " + lesson.getId());
            assertEquals(8, generated.stream().map(ExerciseEntity::getStructureFamily).distinct().count(),
                    () -> "Każda lekcja powinna mieć osiem konstrukcji: " + lesson.getId());
            assertTrue(generated.stream().map(ExerciseEntity::getReasoningKind).distinct().count() >= 6,
                    () -> "Za mało sposobów rozumowania w lekcji: " + lesson.getId());
            assertTrue(generated.stream().map(ExerciseEntity::getInstruction).distinct().count() >= 20,
                    () -> "Polecenia są zbyt powtarzalne w lekcji: " + lesson.getId());
            assertTrue(generated.stream().anyMatch(exercise -> "ERROR".equals(exercise.getReasoningKind())),
                    () -> "Brakuje zadań wykrywających błąd w lekcji: " + lesson.getId());
            assertTrue(generated.stream().anyMatch(exercise -> Set.of("MODEL", "UNITS", "MULTISTEP", "DATA")
                            .contains(exercise.getReasoningKind())),
                    () -> "Brakuje zadań z życia w lekcji: " + lesson.getId());
            assertEquals(java.util.Set.of("EASY", "MEDIUM", "HARD"), generated.stream()
                            .map(ExerciseEntity::getDifficulty).collect(java.util.stream.Collectors.toSet()),
                    () -> "Brak pełnego zakresu trudności w lekcji: " + lesson.getId());
            assertTrue(generated.stream().allMatch(exercise -> exercise.isPublished()
                            && exercise.qualityIssues().isEmpty()
                            && !exercise.getAcceptedAnswers().isEmpty()),
                    () -> "Niekompletne ćwiczenie w lekcji: " + lesson.getId());
            totalPublished += published.size();
        }
        assertTrue(totalPublished >= (long) lessons.size() * 40,
                "Bank powinien mieć co najmniej 40 opublikowanych ćwiczeń na lekcję, ma: " + totalPublished);
    }

    @Test
    void shouldAllowRequestsFromLocalReactApplication() throws Exception {
        mockMvc.perform(get("/api/grades")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        "http://localhost:3000"
                ));
    }
}
