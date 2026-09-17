package pl.matematykapodstawowka.achievement;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.achievement.persistence.AchievementShowcaseEntity;
import pl.matematykapodstawowka.achievement.persistence.AchievementShowcaseRepository;
import pl.matematykapodstawowka.mistakebook.persistence.MistakeNotebookEntryRepository;
import pl.matematykapodstawowka.minigame.persistence.MinigameCompletionRepository;
import pl.matematykapodstawowka.progress.persistence.DailyLearningActivityEntity;
import pl.matematykapodstawowka.progress.persistence.DailyLearningActivityRepository;
import pl.matematykapodstawowka.progress.persistence.ExerciseAttemptRepository;
import pl.matematykapodstawowka.progress.persistence.LessonProgressRepository;
import pl.matematykapodstawowka.progress.persistence.TopicResultRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToLongFunction;

@Service
public class AchievementService {

    private static final int SHOWCASE_LIMIT = 3;
    private static final List<AchievementDefinition> DEFINITIONS = List.of(
            medal("LESSONS_1", "LESSONS", "Odkrywca lekcji", 1, "BRONZE", "Pierwszy krok", "Ukończ pierwszą lekcję.", "△", 1, Stats::lessons),
            medal("LESSONS_2", "LESSONS", "Odkrywca lekcji", 2, "SILVER", "Uczeń wytrwały", "Ukończ 5 różnych lekcji.", "△", 5, Stats::lessons),
            medal("LESSONS_3", "LESSONS", "Odkrywca lekcji", 3, "GOLD", "Łowca wiedzy", "Ukończ 20 różnych lekcji.", "△", 20, Stats::lessons),
            medal("LESSONS_4", "LESSONS", "Odkrywca lekcji", 4, "DIAMOND", "Mistrz programu", "Ukończ 50 różnych lekcji.", "△", 50, Stats::lessons),

            medal("ANSWERS_1", "ANSWERS", "Sprawny rachmistrz", 1, "BRONZE", "Dobra rozgrzewka", "Udziel 10 poprawnych odpowiedzi.", "+", 10, Stats::correctAnswers),
            medal("ANSWERS_2", "ANSWERS", "Sprawny rachmistrz", 2, "SILVER", "Pewna ręka", "Udziel 50 poprawnych odpowiedzi.", "+", 50, Stats::correctAnswers),
            medal("ANSWERS_3", "ANSWERS", "Sprawny rachmistrz", 3, "GOLD", "Dwusetka", "Udziel 200 poprawnych odpowiedzi.", "+", 200, Stats::correctAnswers),
            medal("ANSWERS_4", "ANSWERS", "Sprawny rachmistrz", 4, "DIAMOND", "Matematyczna maszyna", "Udziel 500 poprawnych odpowiedzi.", "+", 500, Stats::correctAnswers),

            medal("TESTS_1", "TESTS", "Zdobywca działów", 1, "BRONZE", "Pierwszy sprawdzian", "Ukończ pierwszy test działowy.", "◇", 1, Stats::tests),
            medal("TESTS_2", "TESTS", "Zdobywca działów", 2, "SILVER", "Pewny siebie", "Ukończ 5 testów działowych.", "◇", 5, Stats::tests),
            medal("TESTS_3", "TESTS", "Zdobywca działów", 3, "GOLD", "Znawca działów", "Ukończ 15 testów działowych.", "◇", 15, Stats::tests),
            medal("TESTS_4", "TESTS", "Zdobywca działów", 4, "DIAMOND", "Egzaminator", "Ukończ 30 testów działowych.", "◇", 30, Stats::tests),

            medal("PERFECT_1", "PERFECT", "Bezbłędne testy", 1, "BRONZE", "Bezbłędny start", "Zdobądź 100% z testu działowego.", "★", 1, Stats::perfectTests),
            medal("PERFECT_2", "PERFECT", "Bezbłędne testy", 2, "SILVER", "Potrójna perfekcja", "Zdobądź 100% z 3 różnych testów.", "★", 3, Stats::perfectTests),
            medal("PERFECT_3", "PERFECT", "Bezbłędne testy", 3, "GOLD", "Złota kolekcja", "Zdobądź 100% z 8 różnych testów.", "★", 8, Stats::perfectTests),
            medal("PERFECT_4", "PERFECT", "Bezbłędne testy", 4, "DIAMOND", "Perfekcjonista", "Zdobądź 100% z 15 różnych testów.", "★", 15, Stats::perfectTests),

            medal("STREAK_1", "STREAK", "Regularna nauka", 1, "BRONZE", "Dobry rytm", "Ucz się przez 3 dni z rzędu.", "◆", 3, Stats::longestStreak),
            medal("STREAK_2", "STREAK", "Regularna nauka", 2, "SILVER", "Pełny tydzień", "Ucz się przez 7 dni z rzędu.", "◆", 7, Stats::longestStreak),
            medal("STREAK_3", "STREAK", "Regularna nauka", 3, "GOLD", "Dwa tygodnie mocy", "Ucz się przez 14 dni z rzędu.", "◆", 14, Stats::longestStreak),
            medal("STREAK_4", "STREAK", "Regularna nauka", 4, "DIAMOND", "Miesiąc konsekwencji", "Ucz się przez 30 dni z rzędu.", "◆", 30, Stats::longestStreak),

            medal("COMEBACK_1", "COMEBACK", "Mistrz poprawy", 1, "BRONZE", "Naprawiam błąd", "Opanuj pierwszy wpis z zeszytu błędów.", "↻", 1, Stats::resolvedMistakes),
            medal("COMEBACK_2", "COMEBACK", "Mistrz poprawy", 2, "SILVER", "Wracam silniejszy", "Opanuj 5 wpisów z zeszytu błędów.", "↻", 5, Stats::resolvedMistakes),
            medal("COMEBACK_3", "COMEBACK", "Mistrz poprawy", 3, "GOLD", "Łowca pomyłek", "Opanuj 15 wpisów z zeszytu błędów.", "↻", 15, Stats::resolvedMistakes),
            medal("COMEBACK_4", "COMEBACK", "Mistrz poprawy", 4, "DIAMOND", "Mistrz powrotów", "Opanuj 30 wpisów z zeszytu błędów.", "↻", 30, Stats::resolvedMistakes),
            medal("GAMES_1", "GAMES", "Mistrz minigier", 1, "BRONZE", "Pierwsza rozgrywka", "Ukończ pierwszą minigrę.", "♟", 1, Stats::games),
            medal("GAMES_2", "GAMES", "Mistrz minigier", 2, "SILVER", "Gracz liczb", "Ukończ 2 różne minigry.", "♟", 2, Stats::games),
            medal("GAMES_3", "GAMES", "Mistrz minigier", 3, "GOLD", "Złoty gracz", "Ukończ 3 różne minigry.", "♟", 3, Stats::games),
            medal("GAMES_4", "GAMES", "Mistrz minigier", 4, "DIAMOND", "Legenda minigier", "Ukończ 4 różne minigry.", "♟", 4, Stats::games)
    );

    private final AccountService accountService;
    private final AchievementShowcaseRepository showcaseRepository;
    private final ExerciseAttemptRepository exerciseAttemptRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final TopicResultRepository topicResultRepository;
    private final DailyLearningActivityRepository dailyLearningActivityRepository;
    private final MistakeNotebookEntryRepository mistakeNotebookEntryRepository;
    private final MinigameCompletionRepository minigameCompletionRepository;

    public AchievementService(
            AccountService accountService,
            AchievementShowcaseRepository showcaseRepository,
            ExerciseAttemptRepository exerciseAttemptRepository,
            LessonProgressRepository lessonProgressRepository,
            TopicResultRepository topicResultRepository,
            DailyLearningActivityRepository dailyLearningActivityRepository,
            MistakeNotebookEntryRepository mistakeNotebookEntryRepository,
            MinigameCompletionRepository minigameCompletionRepository
    ) {
        this.accountService = accountService;
        this.showcaseRepository = showcaseRepository;
        this.exerciseAttemptRepository = exerciseAttemptRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.topicResultRepository = topicResultRepository;
        this.dailyLearningActivityRepository = dailyLearningActivityRepository;
        this.mistakeNotebookEntryRepository = mistakeNotebookEntryRepository;
        this.minigameCompletionRepository = minigameCompletionRepository;
    }

    @Transactional(readOnly = true)
    public AchievementCollectionResponse collection(Authentication authentication) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        return buildCollection(user);
    }

    @Transactional
    public AchievementCollectionResponse updateShowcase(
            Authentication authentication,
            AchievementShowcaseRequest request
    ) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        List<String> requestedIds = request.achievementIds();
        if (new HashSet<>(requestedIds).size() != requestedIds.size()) {
            throw new IllegalArgumentException("Każdy wyróżniony medal może wystąpić tylko raz.");
        }

        Stats stats = buildStats(user.getId());
        Set<String> earnedIds = new HashSet<>();
        DEFINITIONS.stream()
                .filter(definition -> definition.value().applyAsLong(stats) >= definition.requirement())
                .map(AchievementDefinition::id)
                .forEach(earnedIds::add);
        if (!earnedIds.containsAll(requestedIds)) {
            throw new IllegalArgumentException("Możesz wyróżnić tylko zdobyte medale.");
        }

        showcaseRepository.deleteByUser_Id(user.getId());
        showcaseRepository.flush();
        List<AchievementShowcaseEntity> selected = new ArrayList<>();
        for (int index = 0; index < requestedIds.size(); index++) {
            selected.add(new AchievementShowcaseEntity(user, requestedIds.get(index), index + 1));
        }
        showcaseRepository.saveAll(selected);
        return buildCollection(user);
    }

    private AchievementCollectionResponse buildCollection(UserAccountEntity user) {
        Stats stats = buildStats(user.getId());
        Set<String> selectedIds = showcaseRepository.findByUser_IdOrderByDisplayOrderAsc(user.getId()).stream()
                .map(AchievementShowcaseEntity::getAchievementId)
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));

        List<AchievementResponse> achievements = DEFINITIONS.stream().map(definition -> {
            long currentValue = definition.value().applyAsLong(stats);
            boolean earned = currentValue >= definition.requirement();
            int progress = (int) Math.min(100, Math.round(currentValue * 100.0 / definition.requirement()));
            return new AchievementResponse(
                    definition.id(),
                    definition.series(),
                    definition.seriesTitle(),
                    definition.level(),
                    definition.tier(),
                    definition.title(),
                    definition.description(),
                    definition.icon(),
                    definition.requirement(),
                    currentValue,
                    progress,
                    earned,
                    selectedIds.contains(definition.id())
            );
        }).toList();
        int earnedCount = (int) achievements.stream().filter(AchievementResponse::earned).count();
        return new AchievementCollectionResponse(
                earnedCount,
                achievements.size(),
                (int) Math.round(earnedCount * 100.0 / achievements.size()),
                selectedIds.size(),
                SHOWCASE_LIMIT,
                achievements
        );
    }

    private Stats buildStats(Long userId) {
        long lessons = lessonProgressRepository.countByUser_Id(userId);
        long correctAnswers = exerciseAttemptRepository.countByUser_IdAndCorrectTrue(userId);
        var topicResults = topicResultRepository.findByUser_Id(userId);
        long tests = topicResults.stream().mapToLong(result -> result.getAttempts()).sum();
        long perfectTests = topicResults.stream().filter(result -> result.getBestScorePercent() == 100).count();
        long longestStreak = longestStreak(dailyLearningActivityRepository.findByUser_IdOrderByActivityDateDesc(userId));
        long resolvedMistakes = mistakeNotebookEntryRepository
                .findByUser_IdOrderByResolvedAscLastMistakeAtDesc(userId).stream()
                .filter(entry -> entry.isResolved())
                .count();
        long games = minigameCompletionRepository.countByUser_Id(userId);
        return new Stats(lessons, correctAnswers, tests, perfectTests, longestStreak, resolvedMistakes, games);
    }

    private long longestStreak(List<DailyLearningActivityEntity> activities) {
        List<LocalDate> dates = activities.stream()
                .map(DailyLearningActivityEntity::getActivityDate)
                .distinct()
                .sorted()
                .toList();
        long longest = 0;
        long current = 0;
        LocalDate previous = null;
        for (LocalDate date : dates) {
            current = previous != null && date.equals(previous.plusDays(1)) ? current + 1 : 1;
            longest = Math.max(longest, current);
            previous = date;
        }
        return longest;
    }

    private static AchievementDefinition medal(
            String id,
            String series,
            String seriesTitle,
            int level,
            String tier,
            String title,
            String description,
            String icon,
            long requirement,
            ToLongFunction<Stats> value
    ) {
        return new AchievementDefinition(id, series, seriesTitle, level, tier, title, description, icon, requirement, value);
    }

    private record AchievementDefinition(
            String id,
            String series,
            String seriesTitle,
            int level,
            String tier,
            String title,
            String description,
            String icon,
            long requirement,
            ToLongFunction<Stats> value
    ) {
    }

    private record Stats(
            long lessons,
            long correctAnswers,
            long tests,
            long perfectTests,
            long longestStreak,
            long resolvedMistakes,
            long games
    ) {
    }
}
