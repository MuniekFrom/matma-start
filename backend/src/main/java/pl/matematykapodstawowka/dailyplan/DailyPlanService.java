package pl.matematykapodstawowka.dailyplan;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;
import pl.matematykapodstawowka.dailyplan.persistence.DailyPlanItemEntity;
import pl.matematykapodstawowka.dailyplan.persistence.DailyPlanItemRepository;
import pl.matematykapodstawowka.dailyplan.persistence.DailyPlanSource;
import pl.matematykapodstawowka.diagnostic.persistence.DiagnosticItemEntity;
import pl.matematykapodstawowka.diagnostic.persistence.DiagnosticItemRepository;
import pl.matematykapodstawowka.diagnostic.persistence.DiagnosticSessionRepository;
import pl.matematykapodstawowka.diagnostic.persistence.DiagnosticStatus;
import pl.matematykapodstawowka.mistakebook.persistence.MistakeNotebookEntryEntity;
import pl.matematykapodstawowka.mistakebook.persistence.MistakeNotebookEntryRepository;
import pl.matematykapodstawowka.progress.persistence.ExerciseAttemptEntity;
import pl.matematykapodstawowka.progress.persistence.ExerciseAttemptRepository;
import pl.matematykapodstawowka.progress.persistence.LessonProgressEntity;
import pl.matematykapodstawowka.progress.persistence.LessonProgressRepository;
import pl.matematykapodstawowka.review.persistence.SpacedRepetitionStateEntity;
import pl.matematykapodstawowka.review.persistence.SpacedRepetitionStateRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class DailyPlanService {

    private static final int PLAN_SIZE = 8;
    private static final ZoneId POLAND_ZONE = ZoneId.of("Europe/Warsaw");
    private static final String MISTAKE_REASON = "Wracasz do rodzaju zadania, który wcześniej sprawił Ci trudność.";
    private static final String DIAGNOSTIC_REASON = "Diagnoza wskazała, że ten temat wymaga krótkiej powtórki.";
    private static final String CURRENT_REASON = "To kolejny krok w materiale przeznaczonym dla Twojej klasy.";
    private static final String REVIEW_REASON = "Krótka powtórka pomaga zachować ten temat w pamięci na dłużej.";

    private final AccountService accountService;
    private final DailyPlanItemRepository dailyPlanItemRepository;
    private final ExerciseRepository exerciseRepository;
    private final LessonRepository lessonRepository;
    private final TopicRepository topicRepository;
    private final ExerciseAttemptRepository exerciseAttemptRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final MistakeNotebookEntryRepository mistakeNotebookEntryRepository;
    private final DiagnosticSessionRepository diagnosticSessionRepository;
    private final DiagnosticItemRepository diagnosticItemRepository;
    private final SpacedRepetitionStateRepository spacedRepetitionStateRepository;

    public DailyPlanService(
            AccountService accountService,
            DailyPlanItemRepository dailyPlanItemRepository,
            ExerciseRepository exerciseRepository,
            LessonRepository lessonRepository,
            TopicRepository topicRepository,
            ExerciseAttemptRepository exerciseAttemptRepository,
            LessonProgressRepository lessonProgressRepository,
            MistakeNotebookEntryRepository mistakeNotebookEntryRepository,
            DiagnosticSessionRepository diagnosticSessionRepository,
            DiagnosticItemRepository diagnosticItemRepository,
            SpacedRepetitionStateRepository spacedRepetitionStateRepository
    ) {
        this.accountService = accountService;
        this.dailyPlanItemRepository = dailyPlanItemRepository;
        this.exerciseRepository = exerciseRepository;
        this.lessonRepository = lessonRepository;
        this.topicRepository = topicRepository;
        this.exerciseAttemptRepository = exerciseAttemptRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.mistakeNotebookEntryRepository = mistakeNotebookEntryRepository;
        this.diagnosticSessionRepository = diagnosticSessionRepository;
        this.diagnosticItemRepository = diagnosticItemRepository;
        this.spacedRepetitionStateRepository = spacedRepetitionStateRepository;
    }

    @Transactional
    public DailyPlanResponse getToday(Authentication authentication) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        LocalDate today = LocalDate.now(POLAND_ZONE);
        if (user.getGradeNumber() == null) {
            return new DailyPlanResponse(
                    today,
                    null,
                    true,
                    0,
                    0,
                    0,
                    0,
                    "Wybierz klasę w profilu, a przygotujemy zadania dopasowane do Twojego materiału.",
                    List.of()
            );
        }

        List<DailyPlanItemEntity> items = dailyPlanItemRepository
                .findByUser_IdAndPlanDateOrderByItemOrderAsc(user.getId(), today);
        if (items.isEmpty()) {
            items = createPlan(user, today);
        }
        items = items.stream().filter(item -> item.getExercise().isPublished()).toList();

        Instant dayStart = today.atStartOfDay(POLAND_ZONE).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(POLAND_ZONE).toInstant();
        Map<String, Boolean> attemptsToday = new HashMap<>();
        for (ExerciseAttemptEntity attempt : exerciseAttemptRepository
                .findByUser_IdAndCreatedAtBetween(user.getId(), dayStart, dayEnd)) {
            attemptsToday.merge(attempt.getExerciseId(), attempt.isCorrect(), Boolean::logicalOr);
        }

        Map<String, List<ExerciseEntity>> lessonCache = new HashMap<>();
        Map<String, SpacedRepetitionStateEntity> reviewStates = new HashMap<>();
        spacedRepetitionStateRepository.findByUser_Id(user.getId())
                .forEach(state -> reviewStates.put(state.getExerciseId(), state));
        List<DailyPlanTaskResponse> tasks = items.stream()
                .map(item -> toTask(item, attemptsToday, lessonCache, reviewStates))
                .toList();
        int completed = (int) tasks.stream().filter(DailyPlanTaskResponse::completed).count();
        int correct = (int) tasks.stream().filter(DailyPlanTaskResponse::correctToday).count();

        return new DailyPlanResponse(
                today,
                user.getGradeNumber(),
                false,
                tasks.size(),
                completed,
                correct,
                tasks.size() * 3,
                buildSummary(completed, tasks.size()),
                tasks
        );
    }

    private List<DailyPlanItemEntity> createPlan(UserAccountEntity user, LocalDate date) {
        LinkedHashMap<String, Candidate> selected = new LinkedHashMap<>();
        Map<String, List<ExerciseEntity>> lessonCache = new HashMap<>();

        addSpacedReviews(user, date, selected, 3);
        addMistakes(user, date, selected, lessonCache, 2);
        addDiagnostic(user, date, selected, lessonCache, 1);
        addCurrentMaterial(user, date, selected, lessonCache, 2);
        addOlderReview(user, date, selected, lessonCache, 1);
        fillFromGrade(user, date, selected, lessonCache);

        List<DailyPlanItemEntity> items = new ArrayList<>();
        int order = 1;
        for (Candidate candidate : selected.values()) {
            if (order > PLAN_SIZE) break;
            items.add(new DailyPlanItemEntity(
                    user,
                    candidate.exercise(),
                    date,
                    order++,
                    candidate.source(),
                    candidate.reason()
            ));
        }
        return dailyPlanItemRepository.saveAll(items);
    }

    private void addSpacedReviews(
            UserAccountEntity user,
            LocalDate date,
            LinkedHashMap<String, Candidate> selected,
            int limit
    ) {
        int before = selected.size();
        for (SpacedRepetitionStateEntity state : spacedRepetitionStateRepository
                .findByUser_IdAndNextReviewOnLessThanEqualOrderByNextReviewOnAscUpdatedAtAsc(user.getId(), date)) {
            ExerciseEntity exercise = state.getExercise();
            if (exercise.getLessonId() == null
                    || exercise.getExerciseType() != ExerciseType.PRACTICE
                    || !exercise.isPublished()
                    || exercise.getTopic().getGradeNumber() != user.getGradeNumber()) continue;

            String reason = state.getNextReviewOn().isBefore(date)
                    ? "Ta powtórka czeka od " + state.getNextReviewOn() + ". Krótkie przypomnienie odświeży metodę."
                    : "Dzisiaj przypada zaplanowana powtórka po " + state.getIntervalDays() + " dniach.";
            add(selected, exercise, DailyPlanSource.SPACED_REVIEW, reason);
            if (selected.size() - before >= limit) return;
        }
    }

    private void addMistakes(
            UserAccountEntity user,
            LocalDate date,
            LinkedHashMap<String, Candidate> selected,
            Map<String, List<ExerciseEntity>> lessonCache,
            int limit
    ) {
        int before = selected.size();
        for (MistakeNotebookEntryEntity entry : mistakeNotebookEntryRepository
                .findByUser_IdOrderByResolvedAscLastMistakeAtDesc(user.getId())) {
            if (entry.isResolved() || entry.getExercise().getTopic().getGradeNumber() != user.getGradeNumber()) continue;
            ExerciseEntity practice = similarPractice(entry.getExercise(), date, selected, lessonCache);
            add(selected, practice, DailyPlanSource.MISTAKE, MISTAKE_REASON);
            if (selected.size() - before >= limit) return;
        }
    }

    private void addDiagnostic(
            UserAccountEntity user,
            LocalDate date,
            LinkedHashMap<String, Candidate> selected,
            Map<String, List<ExerciseEntity>> lessonCache,
            int limit
    ) {
        var session = diagnosticSessionRepository
                .findTopByUser_IdAndStatusOrderByCompletedAtDesc(user.getId(), DiagnosticStatus.COMPLETED)
                .filter(item -> Objects.equals(item.getGradeNumber(), user.getGradeNumber()));
        if (session.isEmpty()) return;

        int before = selected.size();
        for (DiagnosticItemEntity item : diagnosticItemRepository
                .findBySession_IdOrderByQuestionOrderAsc(session.get().getId())) {
            if (!Boolean.FALSE.equals(item.getCorrect())) continue;
            ExerciseEntity practice = similarPractice(item.getExercise(), date, selected, lessonCache);
            add(selected, practice, DailyPlanSource.DIAGNOSTIC, DIAGNOSTIC_REASON);
            if (selected.size() - before >= limit) return;
        }
    }

    private void addCurrentMaterial(
            UserAccountEntity user,
            LocalDate date,
            LinkedHashMap<String, Candidate> selected,
            Map<String, List<ExerciseEntity>> lessonCache,
            int limit
    ) {
        List<LessonProgressEntity> progress = lessonProgressRepository.findByUser_Id(user.getId());
        Map<String, LessonProgressEntity> byLesson = new HashMap<>();
        progress.forEach(item -> byLesson.put(item.getLessonId(), item));
        int before = selected.size();

        for (LessonProgressEntity weak : progress.stream()
                .filter(item -> item.getBestScorePercent() < 70)
                .sorted(Comparator.comparingInt(LessonProgressEntity::getBestScorePercent))
                .toList()) {
            addFromLesson(weak.getLessonId(), date, selected, lessonCache, DailyPlanSource.CURRENT, CURRENT_REASON, 1);
            if (selected.size() - before >= limit) return;
        }

        for (TopicEntity topic : topicRepository.findByGrade_NumberOrderBySortOrderAsc(user.getGradeNumber())) {
            for (LessonEntity lesson : lessonRepository.findByTopic_IdOrderBySortOrderAsc(topic.getId())) {
                if (byLesson.containsKey(lesson.getId())) continue;
                addFromLesson(lesson.getId(), date, selected, lessonCache, DailyPlanSource.CURRENT, CURRENT_REASON, limit);
                if (selected.size() - before >= limit) return;
            }
        }
    }

    private void addOlderReview(
            UserAccountEntity user,
            LocalDate date,
            LinkedHashMap<String, Candidate> selected,
            Map<String, List<ExerciseEntity>> lessonCache,
            int limit
    ) {
        int before = selected.size();
        for (LessonProgressEntity progress : lessonProgressRepository.findByUser_Id(user.getId()).stream()
                .sorted(Comparator.comparing(LessonProgressEntity::getUpdatedAt))
                .toList()) {
            addFromLesson(progress.getLessonId(), date, selected, lessonCache, DailyPlanSource.REVIEW, REVIEW_REASON, 1);
            if (selected.size() - before >= limit || selected.size() >= PLAN_SIZE) return;
        }
    }

    private void fillFromGrade(
            UserAccountEntity user,
            LocalDate date,
            LinkedHashMap<String, Candidate> selected,
            Map<String, List<ExerciseEntity>> lessonCache
    ) {
        for (TopicEntity topic : topicRepository.findByGrade_NumberOrderBySortOrderAsc(user.getGradeNumber())) {
            for (LessonEntity lesson : lessonRepository.findByTopic_IdOrderBySortOrderAsc(topic.getId())) {
                addFromLesson(lesson.getId(), date, selected, lessonCache, DailyPlanSource.CURRENT, CURRENT_REASON, PLAN_SIZE);
                if (selected.size() >= PLAN_SIZE) return;
            }
        }
    }

    private void addFromLesson(
            String lessonId,
            LocalDate date,
            LinkedHashMap<String, Candidate> selected,
            Map<String, List<ExerciseEntity>> lessonCache,
            DailyPlanSource source,
            String reason,
            int maximumToAdd
    ) {
        int added = 0;
        for (ExerciseEntity exercise : rotated(practiceForLesson(lessonId, lessonCache), date, lessonId)) {
            int sizeBefore = selected.size();
            add(selected, exercise, source, reason);
            if (selected.size() > sizeBefore) added++;
            if (added >= maximumToAdd || selected.size() >= PLAN_SIZE) return;
        }
    }

    private ExerciseEntity similarPractice(
            ExerciseEntity source,
            LocalDate date,
            LinkedHashMap<String, Candidate> selected,
            Map<String, List<ExerciseEntity>> lessonCache
    ) {
        List<ExerciseEntity> candidates = source.getLessonId() == null
                ? exerciseRepository.findByTopic_IdAndExerciseTypeOrderBySortOrderAsc(source.getTopicId(), ExerciseType.PRACTICE)
                : practiceForLesson(source.getLessonId(), lessonCache);
        List<ExerciseEntity> ordered = rotated(candidates.stream().filter(ExerciseEntity::isPublished).toList(), date, source.getId()).stream()
                .filter(item -> !item.getId().equals(source.getId()))
                .sorted(Comparator.comparing((ExerciseEntity item) -> !item.getDifficulty().equals(source.getDifficulty())))
                .toList();
        return ordered.stream()
                .filter(item -> !selected.containsKey(item.getId()))
                .findFirst()
                .orElseGet(() -> source.getExerciseType() == ExerciseType.PRACTICE
                        && source.isPublished()
                        && source.getLessonId() != null
                        && !selected.containsKey(source.getId()) ? source : null);
    }

    private List<ExerciseEntity> practiceForLesson(
            String lessonId,
            Map<String, List<ExerciseEntity>> lessonCache
    ) {
        return lessonCache.computeIfAbsent(
                lessonId,
                id -> exerciseRepository.findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(id, ExerciseType.PRACTICE)
                        .stream().filter(ExerciseEntity::isPublished).toList()
        );
    }

    private List<ExerciseEntity> rotated(List<ExerciseEntity> exercises, LocalDate date, String salt) {
        if (exercises.isEmpty()) return List.of();
        int offset = Math.floorMod(Objects.hash(date.toEpochDay(), salt), exercises.size());
        List<ExerciseEntity> result = new ArrayList<>(exercises.size());
        for (int index = 0; index < exercises.size(); index++) {
            result.add(exercises.get((index + offset) % exercises.size()));
        }
        return result;
    }

    private void add(
            LinkedHashMap<String, Candidate> selected,
            ExerciseEntity exercise,
            DailyPlanSource source,
            String reason
    ) {
        if (exercise == null || exercise.getLessonId() == null || selected.size() >= PLAN_SIZE) return;
        selected.putIfAbsent(exercise.getId(), new Candidate(exercise, source, reason));
    }

    private DailyPlanTaskResponse toTask(
            DailyPlanItemEntity item,
            Map<String, Boolean> attemptsToday,
            Map<String, List<ExerciseEntity>> lessonCache,
            Map<String, SpacedRepetitionStateEntity> reviewStates
    ) {
        ExerciseEntity exercise = item.getExercise();
        List<ExerciseEntity> lessonExercises = practiceForLesson(exercise.getLessonId(), lessonCache);
        int exerciseNumber = 1;
        for (int index = 0; index < lessonExercises.size(); index++) {
            if (lessonExercises.get(index).getId().equals(exercise.getId())) {
                exerciseNumber = index + 1;
                break;
            }
        }
        boolean completed = attemptsToday.containsKey(exercise.getId());
        boolean correct = Boolean.TRUE.equals(attemptsToday.get(exercise.getId()));
        SpacedRepetitionStateEntity reviewState = reviewStates.get(exercise.getId());
        return new DailyPlanTaskResponse(
                item.getItemOrder(),
                exercise.getId(),
                exercise.getTopicId(),
                exercise.getTopic().getTitle(),
                exercise.getLessonId(),
                exercise.getLesson().getTitle(),
                exerciseNumber,
                item.getSource().name(),
                sourceLabel(item.getSource()),
                item.getReason(),
                exercise.getInstruction(),
                exercise.getQuestion(),
                exercise.getDifficulty(),
                answerType(exercise),
                reviewState == null ? null : reviewState.getIntervalDays(),
                reviewState == null ? null : reviewState.getNextReviewOn(),
                completed,
                correct
        );
    }

    private String answerType(ExerciseEntity exercise) {
        return exercise.getAcceptedAnswers().stream().anyMatch(answer -> answer.contains("/"))
                ? "FRACTION"
                : "TEXT";
    }

    private String sourceLabel(DailyPlanSource source) {
        return switch (source) {
            case MISTAKE -> "Napraw błąd";
            case SPACED_REVIEW -> "Powtórka 1–3–7–14";
            case DIAGNOSTIC -> "Po diagnozie";
            case CURRENT -> "Aktualny materiał";
            case REVIEW -> "Powtórka";
        };
    }

    private String buildSummary(int completed, int total) {
        if (total == 0) return "Nie udało się jeszcze dobrać zadań dla tej klasy.";
        if (completed == total) return "Plan wykonany. Dzisiaj utrwaliłeś najważniejsze tematy.";
        if (completed == 0) return "Zacznij od pierwszego zadania. Plan prowadzi od najważniejszych zaległości do spokojnej powtórki.";
        return "Dobra praca — wykonano " + completed + " z " + total + " zadań. Wróć do kolejnego punktu, gdy będziesz gotowy.";
    }

    private record Candidate(ExerciseEntity exercise, DailyPlanSource source, String reason) {
    }
}
