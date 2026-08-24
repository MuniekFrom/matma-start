package pl.matematykapodstawowka.diagnostic;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.common.error.ConflictException;
import pl.matematykapodstawowka.common.error.ResourceNotFoundException;
import pl.matematykapodstawowka.curriculum.CurriculumService;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;
import pl.matematykapodstawowka.diagnostic.persistence.DiagnosticItemEntity;
import pl.matematykapodstawowka.diagnostic.persistence.DiagnosticItemRepository;
import pl.matematykapodstawowka.diagnostic.persistence.DiagnosticSessionEntity;
import pl.matematykapodstawowka.diagnostic.persistence.DiagnosticSessionRepository;
import pl.matematykapodstawowka.diagnostic.persistence.DiagnosticStatus;
import pl.matematykapodstawowka.mistakebook.MistakeNotebookRecorder;
import pl.matematykapodstawowka.mistakebook.persistence.MistakeSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DiagnosticService {

    private static final List<String> DIFFICULTY_CYCLE = List.of("EASY", "MEDIUM", "MEDIUM", "HARD", "EASY", "HARD");

    private final AccountService accountService;
    private final CurriculumService curriculumService;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final ExerciseRepository exerciseRepository;
    private final DiagnosticSessionRepository sessionRepository;
    private final DiagnosticItemRepository itemRepository;
    private final MistakeNotebookRecorder mistakeNotebookRecorder;

    public DiagnosticService(
            AccountService accountService,
            CurriculumService curriculumService,
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            ExerciseRepository exerciseRepository,
            DiagnosticSessionRepository sessionRepository,
            DiagnosticItemRepository itemRepository,
            MistakeNotebookRecorder mistakeNotebookRecorder
    ) {
        this.accountService = accountService;
        this.curriculumService = curriculumService;
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.exerciseRepository = exerciseRepository;
        this.sessionRepository = sessionRepository;
        this.itemRepository = itemRepository;
        this.mistakeNotebookRecorder = mistakeNotebookRecorder;
    }

    @Transactional
    public DiagnosticStartResponse start(Authentication authentication, DiagnosticStartRequest request) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        List<TopicEntity> topics = topicRepository.findByGrade_NumberOrderBySortOrderAsc(request.gradeNumber());
        if (topics.isEmpty()) {
            throw new ResourceNotFoundException("Nie znaleziono programu dla klasy " + request.gradeNumber() + ".");
        }

        DiagnosticSessionEntity session = sessionRepository.save(new DiagnosticSessionEntity(
                user,
                request.gradeNumber(),
                request.questionCount()
        ));
        List<ExerciseEntity> selected = selectBalancedExercises(topics, request.questionCount(), session.getId());
        if (selected.size() < request.questionCount()) {
            throw new ConflictException("Bank zadań tej klasy nie pozwala jeszcze utworzyć tak dokładnej diagnozy.");
        }

        List<DiagnosticItemEntity> items = new ArrayList<>();
        for (int index = 0; index < selected.size(); index++) {
            items.add(new DiagnosticItemEntity(session, selected.get(index), index + 1));
        }
        itemRepository.saveAll(items);

        Map<String, String> topicTitles = topics.stream()
                .collect(Collectors.toMap(TopicEntity::getId, TopicEntity::getTitle));
        return new DiagnosticStartResponse(
                session.getId(),
                session.getGradeNumber(),
                selected.size(),
                estimatedMinutes(selected.size()),
                session.getStartedAt(),
                items.stream().map(item -> toQuestion(item, topicTitles.get(item.getTopicId()))).toList()
        );
    }

    @Transactional
    public DiagnosticReportResponse complete(
            Authentication authentication,
            long sessionId,
            DiagnosticCompleteRequest request
    ) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        DiagnosticSessionEntity session = requireOwnedSession(sessionId, user.getId());
        if (session.getStatus() == DiagnosticStatus.COMPLETED) {
            throw new ConflictException("Ta diagnoza została już zakończona.");
        }

        List<DiagnosticItemEntity> items = itemRepository.findBySession_IdOrderByQuestionOrderAsc(sessionId);
        Map<String, DiagnosticAnswerRequest> submitted = new HashMap<>();
        for (DiagnosticAnswerRequest answer : request.answers()) {
            if (submitted.put(answer.exerciseId(), answer) != null) {
                throw new IllegalArgumentException("Jedno zadanie ma więcej niż jedną odpowiedź.");
            }
        }
        if (submitted.size() != items.size()
                || items.stream().anyMatch(item -> !submitted.containsKey(item.getExerciseId()))) {
            throw new IllegalArgumentException("Odpowiedz albo wybierz „Nie wiem” przy każdym zadaniu.");
        }

        int correctAnswers = 0;
        for (DiagnosticItemEntity item : items) {
            String answer = submitted.get(item.getExerciseId()).answer().trim();
            boolean correct = !answer.isBlank()
                    && curriculumService.checkAnswer(item.getExerciseId(), answer).correct();
            item.recordAnswer(answer, correct);
            mistakeNotebookRecorder.record(
                    user,
                    item.getExercise(),
                    answer,
                    correct,
                    MistakeSource.DIAGNOSTIC
            );
            if (correct) correctAnswers++;
        }
        itemRepository.saveAll(items);

        List<DiagnosticTopicResultResponse> topicResults = analyzeTopics(session.getGradeNumber(), items);
        String summary = buildSummary(topicResults);
        session.complete(items.size(), correctAnswers, summary);
        sessionRepository.save(session);
        return buildReport(session, items, topicResults);
    }

    @Transactional(readOnly = true)
    public DiagnosticReportResponse getReport(Authentication authentication, long sessionId) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        DiagnosticSessionEntity session = requireOwnedSession(sessionId, user.getId());
        if (session.getStatus() != DiagnosticStatus.COMPLETED) {
            throw new ConflictException("Najpierw zakończ diagnozę.");
        }
        List<DiagnosticItemEntity> items = itemRepository.findBySession_IdOrderByQuestionOrderAsc(sessionId);
        return buildReport(session, items, analyzeTopics(session.getGradeNumber(), items));
    }

    @Transactional(readOnly = true)
    public DiagnosticReportResponse latest(Authentication authentication) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        DiagnosticSessionEntity session = sessionRepository
                .findTopByUser_IdAndStatusOrderByCompletedAtDesc(user.getId(), DiagnosticStatus.COMPLETED)
                .orElseThrow(() -> new ResourceNotFoundException("Nie masz jeszcze zakończonej diagnozy."));
        List<DiagnosticItemEntity> items = itemRepository.findBySession_IdOrderByQuestionOrderAsc(session.getId());
        return buildReport(session, items, analyzeTopics(session.getGradeNumber(), items));
    }

    private List<ExerciseEntity> selectBalancedExercises(List<TopicEntity> topics, int count, long sessionId) {
        Map<String, List<ExerciseEntity>> byTopic = new LinkedHashMap<>();
        for (TopicEntity topic : topics) {
            byTopic.put(topic.getId(), exerciseRepository
                    .findByTopic_IdAndExerciseTypeOrderBySortOrderAsc(topic.getId(), ExerciseType.TEST)
                    .stream().filter(ExerciseEntity::isPublished).toList());
        }

        List<ExerciseEntity> selected = new ArrayList<>();
        Set<String> usedIds = new HashSet<>();
        int round = 0;
        boolean addedInRound = true;
        while (selected.size() < count && addedInRound) {
            addedInRound = false;
            String preferredDifficulty = DIFFICULTY_CYCLE.get(round % DIFFICULTY_CYCLE.size());
            for (TopicEntity topic : topics) {
                if (selected.size() >= count) break;
                List<ExerciseEntity> candidates = byTopic.getOrDefault(topic.getId(), List.of());
                ExerciseEntity selectedExercise = chooseExercise(
                        candidates,
                        usedIds,
                        preferredDifficulty,
                        (int) Math.floorMod(sessionId + round + topic.getSortOrder(), Math.max(1, candidates.size()))
                );
                if (selectedExercise != null) {
                    selected.add(selectedExercise);
                    usedIds.add(selectedExercise.getId());
                    addedInRound = true;
                }
            }
            round++;
        }
        return selected;
    }

    private ExerciseEntity chooseExercise(
            List<ExerciseEntity> candidates,
            Set<String> usedIds,
            String preferredDifficulty,
            int offset
    ) {
        for (int pass = 0; pass < 2; pass++) {
            for (int index = 0; index < candidates.size(); index++) {
                ExerciseEntity candidate = candidates.get((offset + index) % candidates.size());
                boolean difficultyMatches = candidate.getDifficulty().equals(preferredDifficulty);
                if (!usedIds.contains(candidate.getId()) && (pass == 1 || difficultyMatches)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private List<DiagnosticTopicResultResponse> analyzeTopics(int gradeNumber, List<DiagnosticItemEntity> items) {
        List<TopicEntity> topics = topicRepository.findByGrade_NumberOrderBySortOrderAsc(gradeNumber);
        Map<String, List<DiagnosticItemEntity>> byTopic = items.stream()
                .collect(Collectors.groupingBy(DiagnosticItemEntity::getTopicId));

        return topics.stream()
                .filter(topic -> byTopic.containsKey(topic.getId()))
                .map(topic -> analyzeTopic(topic, byTopic.get(topic.getId())))
                .toList();
    }

    private DiagnosticTopicResultResponse analyzeTopic(TopicEntity topic, List<DiagnosticItemEntity> items) {
        double possibleWeight = items.stream().mapToDouble(item -> difficultyWeight(item.getDifficulty())).sum();
        double correctWeight = items.stream()
                .filter(item -> Boolean.TRUE.equals(item.getCorrect()))
                .mapToDouble(item -> difficultyWeight(item.getDifficulty()))
                .sum();
        int score = possibleWeight == 0 ? 0 : (int) Math.round(correctWeight * 100 / possibleWeight);
        String status = score >= 75 ? "STRONG" : score >= 40 ? "REVIEW" : "LEARN";
        String confidence = items.size() >= 5 ? "HIGH" : items.size() >= 3 ? "MEDIUM" : "INITIAL";
        LessonEntity lesson = lessonRepository.findByTopic_IdOrderBySortOrderAsc(topic.getId()).stream()
                .findFirst()
                .orElse(null);
        return new DiagnosticTopicResultResponse(
                topic.getId(),
                topic.getTitle(),
                status,
                score,
                (int) items.stream().filter(item -> Boolean.TRUE.equals(item.getCorrect())).count(),
                items.size(),
                confidence,
                lesson == null ? null : lesson.getId(),
                lesson == null ? null : lesson.getTitle()
        );
    }

    private DiagnosticReportResponse buildReport(
            DiagnosticSessionEntity session,
            List<DiagnosticItemEntity> items,
            List<DiagnosticTopicResultResponse> topicResults
    ) {
        Map<String, TopicEntity> topics = topicRepository.findAllById(
                        items.stream().map(DiagnosticItemEntity::getTopicId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(TopicEntity::getId, Function.identity()));
        DiagnosticTopicResultResponse firstStep = topicResults.stream()
                .min(Comparator.comparingInt(DiagnosticTopicResultResponse::masteryScore))
                .orElse(null);
        return new DiagnosticReportResponse(
                session.getId(),
                session.getGradeNumber(),
                session.getRequestedQuestionCount(),
                session.getCorrectAnswers(),
                session.getSummary() == null ? buildSummary(topicResults) : session.getSummary(),
                firstStep == null ? null : firstStep.topicId(),
                firstStep == null ? null : firstStep.recommendedLessonId(),
                firstStep == null ? null : firstStep.recommendedLessonTitle(),
                session.getCompletedAt(),
                topicResults,
                items.stream().map(item -> new DiagnosticAnswerReviewResponse(
                        item.getQuestionOrder(),
                        item.getExerciseId(),
                        item.getTopicId(),
                        topics.get(item.getTopicId()).getTitle(),
                        item.getLessonId(),
                        item.getQuestion(),
                        item.getSubmittedAnswer() == null || item.getSubmittedAnswer().isBlank()
                                ? "Nie wiem"
                                : item.getSubmittedAnswer(),
                        Boolean.TRUE.equals(item.getCorrect()),
                        item.getExplanation()
                )).toList()
        );
    }

    private DiagnosticQuestionResponse toQuestion(DiagnosticItemEntity item, String topicTitle) {
        return new DiagnosticQuestionResponse(
                item.getQuestionOrder(),
                item.getExerciseId(),
                item.getTopicId(),
                topicTitle,
                item.getInstruction(),
                item.getQuestion(),
                item.getDifficulty(),
                item.getExercise().getAcceptedAnswers().stream().anyMatch(answer -> answer.contains("/"))
                        ? "FRACTION"
                        : "TEXT"
        );
    }

    private String buildSummary(List<DiagnosticTopicResultResponse> results) {
        List<String> strong = titlesFor(results, "STRONG");
        List<String> review = titlesFor(results, "REVIEW");
        List<String> learn = titlesFor(results, "LEARN");
        StringBuilder summary = new StringBuilder();
        if (!strong.isEmpty()) summary.append("Dobrze radzisz sobie z: ").append(joinTitles(strong)).append(". ");
        if (!review.isEmpty()) summary.append("Wystarczy krótka powtórka z: ").append(joinTitles(review)).append(". ");
        if (!learn.isEmpty()) summary.append("Najpierw wróć do podstaw w działach: ").append(joinTitles(learn)).append(".");
        if (summary.isEmpty()) summary.append("Diagnoza jest gotowa. Zacznij od działu z najniższym wynikiem i przechodź po kolei przez rekomendowane lekcje.");
        return summary.toString().trim();
    }

    private List<String> titlesFor(List<DiagnosticTopicResultResponse> results, String status) {
        return results.stream().filter(result -> result.status().equals(status))
                .map(DiagnosticTopicResultResponse::topicTitle).toList();
    }

    private String joinTitles(List<String> titles) {
        if (titles.size() <= 3) return String.join(", ", titles);
        return String.join(", ", titles.subList(0, 3)) + " oraz " + (titles.size() - 3) + " innych tematów";
    }

    private DiagnosticSessionEntity requireOwnedSession(long sessionId, long userId) {
        return sessionRepository.findByIdAndUser_Id(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono tej diagnozy."));
    }

    private double difficultyWeight(String difficulty) {
        return switch (difficulty) {
            case "HARD" -> 1.5;
            case "MEDIUM" -> 1.25;
            default -> 1.0;
        };
    }

    private int estimatedMinutes(int count) {
        return (int) Math.ceil(count * 1.35);
    }
}
