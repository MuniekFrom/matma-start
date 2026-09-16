package pl.matematykapodstawowka.progress;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.account.UserResponse;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.common.error.ResourceNotFoundException;
import pl.matematykapodstawowka.curriculum.ExerciseSessionSelector;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;
import pl.matematykapodstawowka.progress.persistence.ExerciseAttemptEntity;
import pl.matematykapodstawowka.progress.persistence.ExerciseAttemptRepository;
import pl.matematykapodstawowka.progress.persistence.DailyLearningActivityEntity;
import pl.matematykapodstawowka.progress.persistence.DailyLearningActivityRepository;
import pl.matematykapodstawowka.progress.persistence.LessonProgressEntity;
import pl.matematykapodstawowka.progress.persistence.LessonProgressRepository;
import pl.matematykapodstawowka.progress.persistence.LearningResumeEntity;
import pl.matematykapodstawowka.progress.persistence.LearningResumeRepository;
import pl.matematykapodstawowka.progress.persistence.MedalType;
import pl.matematykapodstawowka.progress.persistence.TopicResultEntity;
import pl.matematykapodstawowka.progress.persistence.TopicResultRepository;
import pl.matematykapodstawowka.mistakebook.MistakeNotebookRecorder;
import pl.matematykapodstawowka.mistakebook.persistence.MistakeSource;
import pl.matematykapodstawowka.review.SpacedRepetitionService;
import pl.matematykapodstawowka.points.LearningRewardResponse;
import pl.matematykapodstawowka.points.PointAwardResponse;
import pl.matematykapodstawowka.points.PointEventType;
import pl.matematykapodstawowka.points.PointService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ProgressService {

    private static final ZoneId POLAND_ZONE = ZoneId.of("Europe/Warsaw");

    private final AccountService accountService;
    private final ExerciseRepository exerciseRepository;
    private final LessonRepository lessonRepository;
    private final TopicRepository topicRepository;
    private final ExerciseAttemptRepository exerciseAttemptRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final TopicResultRepository topicResultRepository;
    private final DailyLearningActivityRepository dailyLearningActivityRepository;
    private final LearningResumeRepository learningResumeRepository;
    private final MistakeNotebookRecorder mistakeNotebookRecorder;
    private final SpacedRepetitionService spacedRepetitionService;
    private final PointService pointService;

    public ProgressService(
            AccountService accountService,
            ExerciseRepository exerciseRepository,
            LessonRepository lessonRepository,
            TopicRepository topicRepository,
            ExerciseAttemptRepository exerciseAttemptRepository,
            LessonProgressRepository lessonProgressRepository,
            TopicResultRepository topicResultRepository,
            DailyLearningActivityRepository dailyLearningActivityRepository,
            LearningResumeRepository learningResumeRepository,
            MistakeNotebookRecorder mistakeNotebookRecorder,
            SpacedRepetitionService spacedRepetitionService,
            PointService pointService
    ) {
        this.accountService = accountService;
        this.exerciseRepository = exerciseRepository;
        this.lessonRepository = lessonRepository;
        this.topicRepository = topicRepository;
        this.exerciseAttemptRepository = exerciseAttemptRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.topicResultRepository = topicResultRepository;
        this.dailyLearningActivityRepository = dailyLearningActivityRepository;
        this.learningResumeRepository = learningResumeRepository;
        this.mistakeNotebookRecorder = mistakeNotebookRecorder;
        this.spacedRepetitionService = spacedRepetitionService;
        this.pointService = pointService;
    }

    @Transactional
    public void recordExerciseAttempt(
            Authentication authentication,
            String exerciseId,
            String submittedAnswer,
            boolean correct,
            int attemptNumber,
            boolean hintUsed,
            boolean solutionRevealed
    ) {
        accountService.findCurrentUser(authentication).ifPresent(user -> {
            ExerciseEntity exercise = exerciseRepository.findById(exerciseId)
                    .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono zadania: " + exerciseId));
            exerciseAttemptRepository.save(new ExerciseAttemptEntity(
                    user,
                    exercise,
                    submittedAnswer,
                    correct,
                    Math.max(1, attemptNumber),
                    hintUsed,
                    solutionRevealed
            ));
            Long correctedMistakeId = mistakeNotebookRecorder.record(
                    user,
                    exercise,
                    submittedAnswer,
                    correct,
                    exercise.getExerciseType() == pl.matematykapodstawowka.curriculum.persistence.ExerciseType.TEST
                            ? MistakeSource.FINAL_TEST
                            : MistakeSource.PRACTICE
            );
            if (correct) {
                pointService.awardOnce(
                        user,
                        PointEventType.EXERCISE_CORRECT,
                        exercise.getId(),
                        10,
                        "Poprawna odpowiedź",
                        "Po raz pierwszy poprawnie rozwiązano to zadanie."
                );
            }
            if (correctedMistakeId != null) {
                pointService.awardOnce(
                        user,
                        PointEventType.MISTAKE_CORRECTED,
                        Long.toString(correctedMistakeId),
                        40,
                        "Błąd poprawiony",
                        "Poprawnie rozwiązano zadanie zapisane wcześniej w Zeszycie błędów."
                );
            }
            spacedRepetitionService.recordAnswer(user, exercise, correct);
            DailyLearningActivityEntity activity = todayActivity(user);
            activity.recordExercise(correct);
            dailyLearningActivityRepository.save(activity);
            pointService.awardDailyStudy(
                    user,
                    activity.getActivityDate(),
                    buildStreak(user.getId()).currentStreak()
            );
        });
    }

    @Transactional
    public LearningResumeResponse saveResume(
            Authentication authentication,
            String lessonId,
            LearningResumeRequest request
    ) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        LessonEntity lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono lekcji: " + lessonId));
        ExerciseEntity exercise = exerciseRepository.findById(request.exerciseId())
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono ćwiczenia: " + request.exerciseId()));

        if (!lessonId.equals(exercise.getLessonId())) {
            throw new IllegalArgumentException("Ćwiczenie nie należy do wybranej lekcji.");
        }

        LearningResumeEntity resume = learningResumeRepository.findByUser_Id(user.getId())
                .filter(existing -> existing.getLessonId().equals(lessonId))
                .orElseGet(() -> {
                    learningResumeRepository.deleteByUser_Id(user.getId());
                    learningResumeRepository.flush();
                    return new LearningResumeEntity(
                            user,
                            lesson,
                            request.exerciseId(),
                            request.exerciseNumber(),
                            request.totalExercises(),
                            request.difficultyMode()
                    );
                });

        if (resume.getLessonId().equals(lessonId)) {
            resume.update(
                    request.exerciseId(),
                    request.exerciseNumber(),
                    request.totalExercises(),
                    request.difficultyMode()
            );
        }

        return toResumeResponse(learningResumeRepository.save(resume));
    }

    @Transactional
    public LessonProgressItemResponse completeLesson(
            Authentication authentication,
            String lessonId,
            LessonCompletionRequest request
    ) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        LessonEntity lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono lekcji: " + lessonId));
        VerifiedLessonCompletion verified = verifyLessonCompletion(user, lesson, request);
        int scorePercent = percent(verified.correctAnswers(), verified.totalExercises());

        var existing = lessonProgressRepository.findByUser_IdAndLesson_Id(user.getId(), lessonId);
        LessonProgressEntity progress = existing.orElseGet(() -> new LessonProgressEntity(
                        user,
                        lesson,
                        request.difficultyMode(),
                        scorePercent,
                        verified.correctAnswers(),
                        verified.totalExercises(),
                        verified.firstTryAnswers(),
                        verified.assistedAnswers(),
                        verified.reviewAnswers()
                ));

        if (existing.isPresent()) {
            progress.recordSession(
                    request.difficultyMode(),
                    scorePercent,
                    verified.correctAnswers(),
                    verified.totalExercises(),
                    verified.firstTryAnswers(),
                    verified.assistedAnswers(),
                    verified.reviewAnswers()
            );
        }

        lessonProgressRepository.save(progress);
        PointAwardResponse pointAward = pointService.awardOnce(
                user,
                PointEventType.LESSON_COMPLETED,
                lessonId,
                100,
                "Lekcja ukończona",
                "Ukończono lekcję „" + lesson.getTitle() + "”."
        );
        LessonProgressItemResponse response = toLessonResponse(
                progress,
                rewardSummary(List.of(pointAward))
        );
        DailyLearningActivityEntity activity = todayActivity(user);
        activity.recordLesson();
        dailyLearningActivityRepository.save(activity);
        learningResumeRepository.deleteByUser_Id(user.getId());
        return response;
    }

    @Transactional
    public TopicResultItemResponse completeTopic(
            Authentication authentication,
            String topicId,
            TopicCompletionRequest request
    ) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        TopicEntity topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono działu: " + topicId));
        VerifiedTopicCompletion verified = verifyTopicCompletion(user, topic, request);
        int scorePercent = percent(verified.correctAnswers(), verified.totalExercises());
        MedalType medal = medalFor(verified.correctAnswers(), verified.totalExercises());

        var existing = topicResultRepository.findByUser_IdAndTopic_Id(user.getId(), topicId);
        MedalType previousBestMedal = existing.map(TopicResultEntity::getMedal).orElse(MedalType.NONE);
        TopicResultEntity result = existing.orElseGet(() -> new TopicResultEntity(
                user,
                topic,
                scorePercent,
                verified.correctAnswers(),
                verified.totalExercises(),
                medal
        ));
        if (existing.isPresent()) {
            result.recordResult(scorePercent, verified.correctAnswers(), verified.totalExercises(), medal);
        }

        topicResultRepository.save(result);
        List<PointAwardResponse> awards = new ArrayList<>();
        awards.add(pointService.awardOnce(
                user,
                PointEventType.TEST_COMPLETED,
                topicId,
                80,
                "Test działowy ukończony",
                "Ukończono test z działu „" + topic.getTitle() + "”."
        ));
        MedalType bestMedal = result.getMedal();
        int medalPoints = medalPointValue(bestMedal) - medalPointValue(previousBestMedal);
        if (bestMedal != MedalType.NONE && medalPoints > 0) {
            awards.add(pointService.awardOnce(
                    user,
                    PointEventType.TEST_MEDAL,
                    topicId + ":" + bestMedal.name(),
                    medalPoints,
                    medalLabel(bestMedal) + " medal za test",
                    "Zdobyto " + medalLabel(bestMedal).toLowerCase() + " medal w dziale „" + topic.getTitle() + "”."
            ));
        }
        TopicResultItemResponse response = toTopicResponse(result, rewardSummary(awards));
        DailyLearningActivityEntity activity = todayActivity(user);
        activity.recordTest();
        dailyLearningActivityRepository.save(activity);
        return response;
    }

    private int medalPointValue(MedalType medal) {
        return switch (medal) {
            case BRONZE -> 60;
            case SILVER -> 100;
            case GOLD -> 160;
            case NONE -> 0;
        };
    }

    @Transactional(readOnly = true)
    public ProfileProgressResponse dashboard(Authentication authentication) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        Long userId = user.getId();
        List<LessonProgressEntity> allLessonProgress = lessonProgressRepository.findByUser_Id(userId);
        List<TopicResultEntity> allTopicResults = topicResultRepository.findByUser_Id(userId);

        return new ProfileProgressResponse(
                UserResponse.from(user),
                lessonProgressRepository.countByUser_Id(userId),
                lessonRepository.count(),
                exerciseAttemptRepository.countByUser_Id(userId),
                exerciseAttemptRepository.countByUser_IdAndCorrectTrue(userId),
                topicResultRepository.countByUser_Id(userId),
                topicResultRepository.countByUser_IdAndMedal(userId, MedalType.GOLD),
                topicResultRepository.countByUser_IdAndMedal(userId, MedalType.SILVER),
                topicResultRepository.countByUser_IdAndMedal(userId, MedalType.BRONZE),
                buildStreak(userId),
                learningResumeRepository.findByUser_Id(userId)
                        .map(this::toResumeResponse)
                        .orElse(null),
                buildTopicMastery(user, allLessonProgress, allTopicResults),
                lessonProgressRepository.findTop6ByUser_IdOrderByUpdatedAtDesc(userId).stream()
                        .map(this::toLessonResponse)
                        .toList(),
                topicResultRepository.findTop6ByUser_IdOrderByUpdatedAtDesc(userId).stream()
                        .map(this::toTopicResponse)
                        .toList()
        );
    }

    @Transactional(readOnly = true)
    public ProgressMapResponse progressMap(Authentication authentication, int gradeNumber) {
        if (gradeNumber < 1 || gradeNumber > 8) {
            throw new IllegalArgumentException("Numer klasy musi mieścić się w zakresie od 1 do 8.");
        }

        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        List<LessonProgressEntity> lessonProgress = lessonProgressRepository.findByUser_Id(user.getId());
        List<TopicResultEntity> topicResults = topicResultRepository.findByUser_Id(user.getId());

        Map<String, LessonProgressEntity> progressByLesson = new HashMap<>();
        lessonProgress.forEach(progress -> progressByLesson.put(progress.getLessonId(), progress));
        Map<String, TopicResultEntity> resultByTopic = new HashMap<>();
        topicResults.forEach(result -> resultByTopic.put(result.getTopicId(), result));

        List<ProgressMapTopicResponse> mappedTopics = new ArrayList<>();
        int notStartedLessons = 0;
        int learningLessons = 0;
        int reviewLessons = 0;
        int masteredLessons = 0;
        int expertLessons = 0;
        int completedLessons = 0;
        int scoreSum = 0;

        List<TopicEntity> topics = topicRepository.findByGrade_NumberOrderBySortOrderAsc(gradeNumber);
        for (int topicIndex = 0; topicIndex < topics.size(); topicIndex++) {
            TopicEntity topic = topics.get(topicIndex);
            List<LessonEntity> lessons = lessonRepository.findByTopic_IdOrderBySortOrderAsc(topic.getId());
            List<ProgressMapLessonResponse> mappedLessons = new ArrayList<>();
            int topicCompletedLessons = 0;
            int topicScoreSum = 0;
            boolean topicNeedsReview = false;

            for (int lessonIndex = 0; lessonIndex < lessons.size(); lessonIndex++) {
                LessonEntity lesson = lessons.get(lessonIndex);
                LessonProgressEntity progress = progressByLesson.get(lesson.getId());
                String status = lessonMapStatus(progress);
                int score = progress == null ? 0 : progress.getBestScorePercent();

                switch (status) {
                    case "EXPERT" -> expertLessons++;
                    case "MASTERED" -> masteredLessons++;
                    case "REVIEW" -> {
                        reviewLessons++;
                        topicNeedsReview = true;
                    }
                    case "LEARNING" -> learningLessons++;
                    default -> notStartedLessons++;
                }

                if (progress != null) {
                    completedLessons++;
                    topicCompletedLessons++;
                    topicScoreSum += score;
                    scoreSum += score;
                }

                mappedLessons.add(new ProgressMapLessonResponse(
                        lesson.getId(),
                        lesson.getTitle(),
                        lessonIndex + 1,
                        status,
                        score,
                        progress == null ? 0 : progress.getSessionsCompleted(),
                        progress == null ? null : progress.getUpdatedAt()
                ));
            }

            TopicResultEntity testResult = resultByTopic.get(topic.getId());
            Integer testScore = testResult == null ? null : testResult.getBestScorePercent();
            int lessonAverage = topicCompletedLessons == 0
                    ? 0
                    : (int) Math.round(topicScoreSum * 1.0 / topicCompletedLessons);
            int masteryScore = testScore == null
                    ? lessonAverage
                    : topicCompletedLessons == 0
                    ? testScore
                    : (int) Math.round(testScore * 0.65 + lessonAverage * 0.35);

            String topicStatus;
            if (topicCompletedLessons == 0 && testScore == null) {
                topicStatus = "NOT_STARTED";
            } else if (!lessons.isEmpty()
                    && topicCompletedLessons == lessons.size()
                    && testScore != null
                    && testScore >= 95
                    && lessonAverage >= 90) {
                topicStatus = "EXPERT";
            } else if (masteryScore >= 80
                    && (testScore != null || topicCompletedLessons >= Math.max(1, (int) Math.ceil(lessons.size() / 2.0)))) {
                topicStatus = "MASTERED";
            } else if (topicNeedsReview || masteryScore < 50) {
                topicStatus = "REVIEW";
            } else {
                topicStatus = "LEARNING";
            }

            mappedTopics.add(new ProgressMapTopicResponse(
                    topic.getId(),
                    topic.getTitle(),
                    topicIndex + 1,
                    topicStatus,
                    masteryScore,
                    topicCompletedLessons,
                    lessons.size(),
                    testScore,
                    mappedLessons
            ));
        }

        ProgressRecommendation recommendation = findRecommendation(mappedTopics);
        int totalLessons = notStartedLessons + learningLessons + reviewLessons + masteredLessons + expertLessons;
        int progressPercent = totalLessons == 0 ? 0 : (int) Math.round(scoreSum * 1.0 / totalLessons);

        return new ProgressMapResponse(
                gradeNumber,
                progressPercent,
                completedLessons,
                totalLessons,
                notStartedLessons,
                learningLessons,
                reviewLessons,
                masteredLessons,
                expertLessons,
                recommendation.topicId(),
                recommendation.lessonId(),
                recommendation.lessonTitle(),
                recommendation.message(),
                mappedTopics
        );
    }

    private DailyLearningActivityEntity todayActivity(UserAccountEntity user) {
        LocalDate today = LocalDate.now(POLAND_ZONE);
        return dailyLearningActivityRepository.findByUser_IdAndActivityDate(user.getId(), today)
                .orElseGet(() -> new DailyLearningActivityEntity(user, today));
    }

    private LearningStreakResponse buildStreak(Long userId) {
        LocalDate today = LocalDate.now(POLAND_ZONE);
        List<DailyLearningActivityEntity> activities =
                dailyLearningActivityRepository.findByUser_IdOrderByActivityDateDesc(userId);
        Map<LocalDate, DailyLearningActivityEntity> byDate = new HashMap<>();
        activities.forEach(activity -> byDate.put(activity.getActivityDate(), activity));

        LocalDate currentDay = byDate.containsKey(today)
                ? today
                : byDate.containsKey(today.minusDays(1)) ? today.minusDays(1) : null;
        int currentStreak = 0;
        while (currentDay != null && byDate.containsKey(currentDay)) {
            currentStreak++;
            currentDay = currentDay.minusDays(1);
        }

        List<LocalDate> dates = activities.stream()
                .map(DailyLearningActivityEntity::getActivityDate)
                .distinct()
                .sorted()
                .toList();
        int longestStreak = 0;
        int runningStreak = 0;
        LocalDate previous = null;
        for (LocalDate date : dates) {
            runningStreak = previous != null && date.equals(previous.plusDays(1))
                    ? runningStreak + 1
                    : 1;
            longestStreak = Math.max(longestStreak, runningStreak);
            previous = date;
        }

        List<ActivityDayResponse> recentDays = new ArrayList<>();
        for (int offset = 13; offset >= 0; offset--) {
            LocalDate date = today.minusDays(offset);
            DailyLearningActivityEntity activity = byDate.get(date);
            recentDays.add(activity == null
                    ? new ActivityDayResponse(date, false, 0, 0, 0, 0)
                    : new ActivityDayResponse(
                            date,
                            true,
                            activity.getExerciseAttempts(),
                            activity.getCorrectAttempts(),
                            activity.getCompletedLessons(),
                            activity.getCompletedTests()
                    ));
        }

        DailyLearningActivityEntity todayActivity = byDate.get(today);
        return new LearningStreakResponse(
                currentStreak,
                longestStreak,
                todayActivity != null,
                todayActivity == null ? 0 : todayActivity.getExerciseAttempts(),
                recentDays
        );
    }

    private List<TopicMasteryResponse> buildTopicMastery(
            UserAccountEntity user,
            List<LessonProgressEntity> lessonProgress,
            List<TopicResultEntity> topicResults
    ) {
        Map<String, List<LessonProgressEntity>> lessonsByTopic = new HashMap<>();
        lessonProgress.forEach(progress -> lessonsByTopic
                .computeIfAbsent(progress.getTopicId(), ignored -> new ArrayList<>())
                .add(progress));
        Map<String, TopicResultEntity> resultByTopic = new HashMap<>();
        topicResults.forEach(result -> resultByTopic.put(result.getTopicId(), result));

        List<TopicEntity> topics;
        if (user.getGradeNumber() != null) {
            topics = topicRepository.findByGrade_NumberOrderBySortOrderAsc(user.getGradeNumber());
        } else {
            Set<String> topicIds = new HashSet<>(lessonsByTopic.keySet());
            topicIds.addAll(resultByTopic.keySet());
            topics = topicRepository.findAllById(topicIds).stream()
                    .sorted(Comparator.comparing(TopicEntity::getGradeNumber)
                            .thenComparing(TopicEntity::getSortOrder))
                    .toList();
        }

        return topics.stream().map(topic -> {
            List<LessonProgressEntity> topicLessons = lessonsByTopic.getOrDefault(topic.getId(), List.of());
            TopicResultEntity testResult = resultByTopic.get(topic.getId());
            int completedLessons = topicLessons.size();
            int totalLessons = (int) lessonRepository.countByTopic_Id(topic.getId());
            boolean hasLessons = completedLessons > 0;
            boolean hasTest = testResult != null;

            int lessonScore = hasLessons
                    ? (int) Math.round(topicLessons.stream()
                            .mapToInt(LessonProgressEntity::getBestScorePercent)
                            .average()
                            .orElse(0))
                    : 0;
            int masteryScore = hasLessons && hasTest
                    ? (int) Math.round(testResult.getBestScorePercent() * 0.65 + lessonScore * 0.35)
                    : hasTest ? testResult.getBestScorePercent() : lessonScore;

            String status;
            if (!hasLessons && !hasTest) {
                status = "NOT_STARTED";
            } else if (masteryScore >= 80
                    && (hasTest || completedLessons >= Math.max(1, (int) Math.ceil(totalLessons / 2.0)))) {
                status = "MASTERED";
            } else if (masteryScore < 50) {
                status = "REVIEW";
            } else {
                status = "PRACTICING";
            }

            Instant lastPracticedAt = topicLessons.stream()
                    .map(LessonProgressEntity::getUpdatedAt)
                    .max(Comparator.naturalOrder())
                    .orElse(null);
            if (testResult != null
                    && (lastPracticedAt == null || testResult.getUpdatedAt().isAfter(lastPracticedAt))) {
                lastPracticedAt = testResult.getUpdatedAt();
            }

            return new TopicMasteryResponse(
                    topic.getId(),
                    topic.getTitle(),
                    topic.getGradeNumber(),
                    status,
                    masteryScore,
                    completedLessons,
                    totalLessons,
                    lastPracticedAt
            );
        }).toList();
    }

    private String lessonMapStatus(LessonProgressEntity progress) {
        if (progress == null) return "NOT_STARTED";
        if (progress.getBestScorePercent() < 50) return "REVIEW";
        if (progress.getBestScorePercent() >= 95 && progress.getSessionsCompleted() >= 2) return "EXPERT";
        if (progress.getBestScorePercent() >= 80) return "MASTERED";
        return "LEARNING";
    }

    private ProgressRecommendation findRecommendation(List<ProgressMapTopicResponse> topics) {
        for (String preferredStatus : List.of("REVIEW", "LEARNING", "NOT_STARTED")) {
            for (ProgressMapTopicResponse topic : topics) {
                for (ProgressMapLessonResponse lesson : topic.lessons()) {
                    if (preferredStatus.equals(lesson.status())) {
                        String message = switch (preferredStatus) {
                            case "REVIEW" -> "Wróć do tej lekcji i popraw najtrudniejsze przykłady.";
                            case "LEARNING" -> "Dokończ ćwiczenia, aby utrwalić ten temat.";
                            default -> "Rozpocznij tę lekcję jako kolejny krok w programie.";
                        };
                        return new ProgressRecommendation(
                                topic.topicId(), lesson.lessonId(), lesson.lessonTitle(), message
                        );
                    }
                }
            }
        }
        return new ProgressRecommendation(
                null,
                null,
                null,
                "Wszystkie lekcje tej klasy są opanowane. Powtarzaj testy, aby utrzymać mistrzostwo."
        );
    }

    private record ProgressRecommendation(
            String topicId,
            String lessonId,
            String lessonTitle,
            String message
    ) {
    }

    private LearningResumeResponse toResumeResponse(LearningResumeEntity resume) {
        return new LearningResumeResponse(
                resume.getLessonId(),
                resume.getLessonTitle(),
                resume.getTopicId(),
                resume.getExerciseId(),
                resume.getExerciseNumber(),
                resume.getTotalExercises(),
                resume.getDifficultyMode(),
                resume.getUpdatedAt()
        );
    }

    private LessonProgressItemResponse toLessonResponse(LessonProgressEntity progress) {
        return toLessonResponse(progress, null);
    }

    private LessonProgressItemResponse toLessonResponse(
            LessonProgressEntity progress,
            LearningRewardResponse reward
    ) {
        return new LessonProgressItemResponse(
                progress.getLessonId(),
                progress.getLessonTitle(),
                progress.getTopicId(),
                progress.getLatestDifficultyMode(),
                progress.getBestScorePercent(),
                progress.getSessionsCompleted(),
                progress.getUpdatedAt(),
                reward
        );
    }

    private TopicResultItemResponse toTopicResponse(TopicResultEntity result) {
        return toTopicResponse(result, null);
    }

    private TopicResultItemResponse toTopicResponse(
            TopicResultEntity result,
            LearningRewardResponse reward
    ) {
        return new TopicResultItemResponse(
                result.getTopicId(),
                result.getTopicTitle(),
                result.getGradeNumber(),
                result.getBestScorePercent(),
                result.getMedal().name(),
                result.getAttempts(),
                result.getUpdatedAt(),
                reward
        );
    }

    private VerifiedLessonCompletion verifyLessonCompletion(
            UserAccountEntity user,
            LessonEntity lesson,
            LessonCompletionRequest request
    ) {
        List<ExerciseEntity> allEligible = exerciseRepository
                .findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(lesson.getId(), ExerciseType.PRACTICE)
                .stream()
                .filter(ExerciseEntity::isPublished)
                .filter(exercise -> ExerciseSessionSelector.matchesMode(exercise, request.difficultyMode()))
                .toList();
        List<ExerciseEntity> eligible = allEligible;
        Map<String, ExerciseAttemptEntity> latest = latestAttempts(
                exerciseAttemptRepository.findLatestCandidatesForLesson(
                        user.getId(), lesson.getId(), ExerciseType.PRACTICE
                )
        );
        if (request.exerciseIds() != null && !request.exerciseIds().isEmpty()) {
            Map<String, ExerciseEntity> byId = allEligible.stream()
                    .collect(java.util.stream.Collectors.toMap(ExerciseEntity::getId, exercise -> exercise));
            eligible = request.exerciseIds().stream()
                    .map(byId::get)
                    .toList();
            if (eligible.stream().anyMatch(java.util.Objects::isNull)) {
                throw new IllegalArgumentException("Sesja zawiera ćwiczenie spoza wybranej lekcji lub poziomu.");
            }
        } else {
            // Zgodność ze starszymi klientami: sesję rozpoznajemy po zadaniach,
            // na które użytkownik faktycznie odpowiedział. Nowy frontend zawsze wysyła exerciseIds.
            eligible = allEligible.stream()
                    .filter(exercise -> latest.containsKey(exercise.getId()))
                    .toList();
        }
        if (eligible.isEmpty() || request.totalExercises() != eligible.size()) {
            throw new IllegalArgumentException("Liczba ćwiczeń nie zgadza się z wybranym trybem lekcji.");
        }

        if (eligible.stream().anyMatch(exercise -> !latest.containsKey(exercise.getId()))) {
            throw new IllegalArgumentException("Najpierw przejdź przez wszystkie ćwiczenia tej sesji.");
        }

        int correct = 0;
        int firstTry = 0;
        for (ExerciseEntity exercise : eligible) {
            ExerciseAttemptEntity attempt = latest.get(exercise.getId());
            if (attempt.isCorrect()) {
                correct++;
                if (attempt.getAttemptNumber() == 1 && !attempt.isHintUsed()) firstTry++;
            }
        }
        int assisted = correct - firstTry;
        int review = eligible.size() - correct;
        if (request.correctAnswers() != correct
                || request.firstTryAnswers() != firstTry
                || request.assistedAnswers() != assisted
                || request.reviewAnswers() != review) {
            throw new IllegalArgumentException("Podsumowanie lekcji nie zgadza się z zapisanymi odpowiedziami.");
        }
        return new VerifiedLessonCompletion(eligible.size(), correct, firstTry, assisted, review);
    }

    private VerifiedTopicCompletion verifyTopicCompletion(
            UserAccountEntity user,
            TopicEntity topic,
            TopicCompletionRequest request
    ) {
        List<ExerciseEntity> testExercises = exerciseRepository
                .findByTopic_IdAndExerciseTypeOrderBySortOrderAsc(topic.getId(), ExerciseType.TEST)
                .stream()
                .filter(ExerciseEntity::isPublished)
                .toList();
        if (testExercises.isEmpty() || request.totalExercises() != testExercises.size()) {
            throw new IllegalArgumentException("Liczba zadań nie zgadza się z testem działowym.");
        }

        Map<String, ExerciseAttemptEntity> latest = latestAttempts(
                exerciseAttemptRepository.findLatestCandidatesForTopic(
                        user.getId(), topic.getId(), ExerciseType.TEST
                )
        );
        if (testExercises.stream().anyMatch(exercise -> !latest.containsKey(exercise.getId()))) {
            throw new IllegalArgumentException("Najpierw odpowiedz na wszystkie pytania testu.");
        }
        int correct = (int) testExercises.stream()
                .filter(exercise -> latest.get(exercise.getId()).isCorrect())
                .count();
        if (request.correctAnswers() != correct) {
            throw new IllegalArgumentException("Wynik testu nie zgadza się z odpowiedziami sprawdzonymi przez serwer.");
        }
        return new VerifiedTopicCompletion(testExercises.size(), correct);
    }

    private Map<String, ExerciseAttemptEntity> latestAttempts(List<ExerciseAttemptEntity> attempts) {
        Map<String, ExerciseAttemptEntity> latest = new HashMap<>();
        attempts.forEach(attempt -> latest.putIfAbsent(attempt.getExerciseId(), attempt));
        return latest;
    }

    private LearningRewardResponse rewardSummary(List<PointAwardResponse> awards) {
        PointAwardResponse latest = awards.getLast();
        return new LearningRewardResponse(
                awards.stream().mapToInt(PointAwardResponse::pointsAwarded).sum(),
                latest.totalPoints(),
                latest.level(),
                awards.stream().anyMatch(PointAwardResponse::levelUp),
                awards.stream().filter(PointAwardResponse::awarded).map(PointAwardResponse::title).toList()
        );
    }

    private String medalLabel(MedalType medal) {
        return switch (medal) {
            case GOLD -> "Złoty";
            case SILVER -> "Srebrny";
            case BRONZE -> "Brązowy";
            default -> "Bez";
        };
    }

    private int percent(int correctAnswers, int totalExercises) {
        return (int) Math.round(correctAnswers * 100.0 / totalExercises);
    }

    private MedalType medalFor(int correctAnswers, int totalExercises) {
        if (correctAnswers == totalExercises) {
            return MedalType.GOLD;
        }
        if (correctAnswers >= Math.ceil(totalExercises * 0.75)) {
            return MedalType.SILVER;
        }
        if (correctAnswers >= Math.ceil(totalExercises * 0.5)) {
            return MedalType.BRONZE;
        }
        return MedalType.NONE;
    }

    private record VerifiedLessonCompletion(
            int totalExercises,
            int correctAnswers,
            int firstTryAnswers,
            int assistedAnswers,
            int reviewAnswers
    ) {
    }

    private record VerifiedTopicCompletion(int totalExercises, int correctAnswers) {
    }
}
