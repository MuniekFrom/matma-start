package pl.matematykapodstawowka.mistakebook;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.common.error.ResourceNotFoundException;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.mistakebook.persistence.MistakeNotebookEntryEntity;
import pl.matematykapodstawowka.mistakebook.persistence.MistakeNotebookEntryRepository;
import pl.matematykapodstawowka.points.PointEventType;
import pl.matematykapodstawowka.points.PointService;
import pl.matematykapodstawowka.progress.persistence.ExerciseAttemptRepository;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class MistakeNotebookService {

    private final AccountService accountService;
    private final MistakeNotebookEntryRepository entryRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseAttemptRepository exerciseAttemptRepository;
    private final PointService pointService;

    public MistakeNotebookService(
            AccountService accountService,
            MistakeNotebookEntryRepository entryRepository,
            ExerciseRepository exerciseRepository,
            ExerciseAttemptRepository exerciseAttemptRepository,
            PointService pointService
    ) {
        this.accountService = accountService;
        this.entryRepository = entryRepository;
        this.exerciseRepository = exerciseRepository;
        this.exerciseAttemptRepository = exerciseAttemptRepository;
        this.pointService = pointService;
    }

    @Transactional(readOnly = true)
    public MistakeNotebookResponse getNotebook(
            Authentication authentication,
            String requestedStatus,
            Integer gradeNumber
    ) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        String status = normalizeStatus(requestedStatus);
        List<MistakeNotebookEntryEntity> allEntries = entryRepository
                .findByUser_IdOrderByResolvedAscLastMistakeAtDesc(user.getId());

        long activeCount = allEntries.stream().filter(entry -> !entry.isResolved()).count();
        long resolvedCount = allEntries.size() - activeCount;
        long totalMistakes = allEntries.stream().mapToLong(MistakeNotebookEntryEntity::getMistakeCount).sum();
        int recoveryRate = allEntries.isEmpty() ? 0 : (int) Math.round(resolvedCount * 100.0 / allEntries.size());
        Map<String, List<ExerciseEntity>> lessonExerciseCache = new HashMap<>();

        List<MistakeNotebookEntryResponse> visibleEntries = allEntries.stream()
                .filter(entry -> status.equals("ALL")
                        || status.equals("RESOLVED") == entry.isResolved())
                .filter(entry -> gradeNumber == null
                        || entry.getExercise().getTopic().getGradeNumber() == gradeNumber)
                .map(entry -> toResponse(entry, lessonExerciseCache))
                .toList();

        return new MistakeNotebookResponse(
                activeCount,
                resolvedCount,
                totalMistakes,
                recoveryRate,
                visibleEntries
        );
    }

    @Transactional
    public void resolve(Authentication authentication, long entryId, ResolveMistakeRequest request) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        MistakeNotebookEntryEntity entry = requireOwnedEntry(entryId, user.getId());
        boolean alreadyResolved = entry.isResolved();
        ExerciseEntity resolutionExercise = entry.getExercise();
        if (request != null && request.resolutionExerciseId() != null
                && !request.resolutionExerciseId().isBlank()) {
            resolutionExercise = exerciseRepository.findById(request.resolutionExerciseId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Nie znaleziono zadania powtórkowego: " + request.resolutionExerciseId()
                    ));
            if (!resolutionExercise.getTopicId().equals(entry.getExercise().getTopicId())) {
                throw new IllegalArgumentException("Zadanie powtórkowe musi dotyczyć tego samego działu.");
            }
        }
        if (!exerciseAttemptRepository.existsByUser_IdAndExercise_IdAndCorrectTrue(
                user.getId(), resolutionExercise.getId()
        )) {
            throw new IllegalArgumentException("Najpierw rozwiąż poprawnie zadanie powtórkowe.");
        }
        entry.resolve(resolutionExercise);
        entryRepository.save(entry);
        if (!alreadyResolved) {
            pointService.awardOnce(
                    user,
                    PointEventType.MISTAKE_CORRECTED,
                    Long.toString(entry.getId()),
                    40,
                    "Błąd poprawiony",
                    "Poprawnie rozwiązano zadanie z Zeszytu błędów."
            );
        }
    }

    @Transactional
    public void reopen(Authentication authentication, long entryId) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        MistakeNotebookEntryEntity entry = requireOwnedEntry(entryId, user.getId());
        entry.reopen();
        entryRepository.save(entry);
    }

    private MistakeNotebookEntryEntity requireOwnedEntry(long entryId, long userId) {
        return entryRepository.findByIdAndUser_Id(entryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono wpisu w Twoim zeszycie błędów."));
    }

    private MistakeNotebookEntryResponse toResponse(
            MistakeNotebookEntryEntity entry,
            Map<String, List<ExerciseEntity>> lessonExerciseCache
    ) {
        ExerciseEntity exercise = entry.getExercise();
        SimilarTarget similar = findSimilarExercise(exercise, lessonExerciseCache);
        String correctAnswer = exercise.getAcceptedAnswers().stream()
                .sorted(Comparator.comparingInt(String::length).thenComparing(String::compareTo))
                .findFirst()
                .orElse("Sprawdź rozwiązanie krok po kroku");
        String submittedAnswer = entry.getLastSubmittedAnswer().isBlank()
                ? "Nie podano odpowiedzi"
                : entry.getLastSubmittedAnswer();

        return new MistakeNotebookEntryResponse(
                entry.getId(),
                exercise.getTopic().getGradeNumber(),
                exercise.getTopicId(),
                exercise.getTopic().getTitle(),
                exercise.getLessonId(),
                exercise.getLesson() == null ? null : exercise.getLesson().getTitle(),
                exercise.getId(),
                exercise.getInstruction(),
                exercise.getQuestion(),
                exercise.getDifficulty(),
                answerType(exercise),
                submittedAnswer,
                correctAnswer,
                buildMistakeExplanation(entry, exercise),
                exercise.getExplanation(),
                entry.getMistakeCount(),
                entry.getSource().name(),
                entry.getFirstMistakeAt(),
                entry.getLastMistakeAt(),
                entry.isResolved(),
                entry.getResolvedAt(),
                similar == null ? null : similar.exerciseId(),
                similar == null ? null : similar.lessonId(),
                similar == null ? null : similar.exerciseNumber()
        );
    }

    private SimilarTarget findSimilarExercise(
            ExerciseEntity source,
            Map<String, List<ExerciseEntity>> lessonExerciseCache
    ) {
        List<ExerciseEntity> candidates = source.getLessonId() == null
                ? exerciseRepository.findByTopic_IdAndExerciseTypeOrderBySortOrderAsc(
                        source.getTopicId(), ExerciseType.PRACTICE
                )
                : lessonExerciseCache.computeIfAbsent(
                        source.getLessonId(),
                        lessonId -> exerciseRepository.findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(
                                lessonId, ExerciseType.PRACTICE
                        ).stream().filter(ExerciseEntity::isPublished).toList()
                );
        ExerciseEntity selected = candidates.stream().filter(ExerciseEntity::isPublished)
                .filter(candidate -> !candidate.getId().equals(source.getId()))
                .filter(candidate -> candidate.getDifficulty().equals(source.getDifficulty()))
                .findFirst()
                .orElseGet(() -> candidates.stream()
                        .filter(candidate -> !candidate.getId().equals(source.getId()))
                        .findFirst()
                        .orElse(null));
        if (selected == null || selected.getLessonId() == null) return null;

        List<ExerciseEntity> lessonExercises = lessonExerciseCache.computeIfAbsent(
                selected.getLessonId(),
                lessonId -> exerciseRepository.findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(
                        lessonId, ExerciseType.PRACTICE
                ).stream().filter(ExerciseEntity::isPublished).toList()
        );
        int exerciseNumber = 1;
        for (int index = 0; index < lessonExercises.size(); index++) {
            if (lessonExercises.get(index).getId().equals(selected.getId())) {
                exerciseNumber = index + 1;
                break;
            }
        }
        return new SimilarTarget(selected.getId(), selected.getLessonId(), exerciseNumber);
    }

    private String buildMistakeExplanation(MistakeNotebookEntryEntity entry, ExerciseEntity exercise) {
        if (entry.getLastSubmittedAnswer().isBlank()) {
            return "To zadanie zostało pominięte. Zacznij od nazwania danych i wybierz jedną regułę, której wymaga pytanie. Wskazówka: "
                    + exercise.getHint();
        }
        return "Twoja odpowiedź „" + entry.getLastSubmittedAnswer()
                + "” nie prowadzi do poprawnego wyniku. Nie poprawiaj wyłącznie ostatniej liczby — wróć do kroku, w którym wybierasz działanie. Wskazówka: "
                + exercise.getHint();
    }

    private String answerType(ExerciseEntity exercise) {
        return exercise.getAcceptedAnswers().stream().anyMatch(answer -> answer.contains("/"))
                ? "FRACTION"
                : "TEXT";
    }

    private String normalizeStatus(String requestedStatus) {
        String status = requestedStatus == null ? "ACTIVE" : requestedStatus.trim().toUpperCase(Locale.ROOT);
        if (!List.of("ACTIVE", "RESOLVED", "ALL").contains(status)) {
            throw new IllegalArgumentException("Nieznany filtr zeszytu błędów.");
        }
        return status;
    }

    private record SimilarTarget(String exerciseId, String lessonId, int exerciseNumber) {
    }
}
