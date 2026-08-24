package pl.matematykapodstawowka.points;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.points.persistence.PointEventEntity;
import pl.matematykapodstawowka.points.persistence.PointEventRepository;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class PointService {

    private static final int LEVEL_FACTOR = 250;

    private final AccountService accountService;
    private final PointEventRepository pointEventRepository;

    public PointService(AccountService accountService, PointEventRepository pointEventRepository) {
        this.accountService = accountService;
        this.pointEventRepository = pointEventRepository;
    }

    @Transactional
    public PointAwardResponse awardOnce(
            UserAccountEntity user,
            PointEventType type,
            String eventKey,
            int points,
            String title,
            String description
    ) {
        long before = pointEventRepository.sumPointsByUserId(user.getId());
        int levelBefore = levelFor(before);
        if (pointEventRepository.existsByUser_IdAndEventTypeAndEventKey(user.getId(), type, eventKey)) {
            return new PointAwardResponse(false, 0, before, levelBefore, false, title);
        }

        pointEventRepository.save(new PointEventEntity(user, type, eventKey, points, title, description));
        long total = before + points;
        int level = levelFor(total);
        return new PointAwardResponse(true, points, total, level, level > levelBefore, title);
    }

    @Transactional
    public void awardDailyStudy(UserAccountEntity user, LocalDate date, int currentStreak) {
        awardOnce(
                user,
                PointEventType.DAILY_STUDY,
                date.toString(),
                20,
                "Dzień nauki",
                "Wykonano pierwsze zadanie tego dnia."
        );

        Map<Integer, Integer> milestones = Map.of(3, 50, 7, 100, 14, 200, 30, 400);
        Integer milestonePoints = milestones.get(currentStreak);
        if (milestonePoints != null) {
            awardOnce(
                    user,
                    PointEventType.STREAK_MILESTONE,
                    Integer.toString(currentStreak),
                    milestonePoints,
                    "Seria " + currentStreak + " dni",
                    "Nauka była kontynuowana przez " + currentStreak + " dni z rzędu."
            );
        }
    }

    @Transactional(readOnly = true)
    public PointSummaryResponse summary(Authentication authentication) {
        UserAccountEntity user = accountService.requireCurrentUser(authentication);
        return summary(user);
    }

    @Transactional(readOnly = true)
    public PointSummaryResponse summary(UserAccountEntity user) {
        long total = pointEventRepository.sumPointsByUserId(user.getId());
        int level = levelFor(total);
        long currentStart = thresholdForLevel(level);
        long next = thresholdForLevel(level + 1);
        long intoLevel = total - currentStart;
        long span = next - currentStart;
        int progress = span == 0 ? 100 : (int) Math.min(100, Math.round(intoLevel * 100.0 / span));

        Map<PointEventType, Long> totals = new EnumMap<>(PointEventType.class);
        for (Object[] row : pointEventRepository.sumPointsByType(user.getId())) {
            totals.put((PointEventType) row[0], ((Number) row[1]).longValue());
        }

        List<PointSourceSummaryResponse> sources = Arrays.stream(PointEventType.values())
                .map(type -> new PointSourceSummaryResponse(type.name(), sourceLabel(type), totals.getOrDefault(type, 0L)))
                .filter(source -> source.points() > 0)
                .toList();

        return new PointSummaryResponse(
                total,
                level,
                levelTitle(level),
                currentStart,
                next,
                intoLevel,
                Math.max(0, next - total),
                progress,
                sources,
                pointEventRepository.findTop50ByUser_IdOrderByCreatedAtDescIdDesc(user.getId()).stream()
                        .map(PointEventResponse::from)
                        .toList()
        );
    }

    public static String sourceLabel(PointEventType type) {
        return switch (type) {
            case EXERCISE_CORRECT -> "Poprawne odpowiedzi";
            case LESSON_COMPLETED -> "Ukończone lekcje";
            case TEST_COMPLETED -> "Testy działowe";
            case TEST_MEDAL -> "Medale za testy";
            case DAILY_STUDY -> "Codzienna nauka";
            case STREAK_MILESTONE -> "Serie nauki";
            case MISTAKE_CORRECTED -> "Poprawione błędy";
        };
    }

    private int levelFor(long totalPoints) {
        int level = 1;
        while (totalPoints >= thresholdForLevel(level + 1)) level++;
        return level;
    }

    private long thresholdForLevel(int level) {
        long completedLevels = Math.max(0, level - 1L);
        return LEVEL_FACTOR * completedLevels * completedLevels;
    }

    private String levelTitle(int level) {
        if (level >= 10) return "Mistrz matematyki";
        if (level >= 7) return "Strateg";
        if (level >= 5) return "Rachmistrz";
        if (level >= 3) return "Odkrywca metod";
        return "Matematyczny odkrywca";
    }
}

