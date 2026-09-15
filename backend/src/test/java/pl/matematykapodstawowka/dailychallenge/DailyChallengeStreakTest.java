package pl.matematykapodstawowka.dailychallenge;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class DailyChallengeStreakTest {
    private final LocalDate today = LocalDate.of(2026, 9, 15);
    @Test void emptyHistoryStartsAtZero() {
        assertEquals(new DailyChallengeStreak(0, 0), DailyChallengeStreak.from(List.of(), today));
    }
    @Test void preservesYesterdayStreakUntilEndOfToday() {
        assertEquals(new DailyChallengeStreak(2, 2),
                DailyChallengeStreak.from(List.of(today.minusDays(2), today.minusDays(1)), today));
    }
    @Test void ignoresDuplicatesAndFutureDates() {
        assertEquals(new DailyChallengeStreak(2, 2),
                DailyChallengeStreak.from(List.of(today, today, today.plusDays(1), today.minusDays(1)), today));
    }
    @Test void missedDayResetsCurrentButPreservesRecord() {
        var dates = List.of(today.minusDays(2), today.minusDays(3), today.minusDays(4));
        assertEquals(new DailyChallengeStreak(0, 3), DailyChallengeStreak.from(dates, today));
        assertEquals(new DailyChallengeStreak(1, 3), DailyChallengeStreak.from(
                List.of(today, today.minusDays(2), today.minusDays(3), today.minusDays(4)), today));
    }
    @Test void handlesYearBoundary() {
        assertEquals(new DailyChallengeStreak(3, 3), DailyChallengeStreak.from(
                List.of(LocalDate.of(2025,12,30), LocalDate.of(2025,12,31), LocalDate.of(2026,1,1)),
                LocalDate.of(2026,1,1)));
    }
}
