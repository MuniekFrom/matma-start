package pl.matematykapodstawowka.dailychallenge;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
public record DailyChallengeStreak(int current, int best) {
    public static DailyChallengeStreak from(List<LocalDate> completedDates, LocalDate today) {
        List<LocalDate> dates = completedDates.stream().filter(date -> !date.isAfter(today))
                .distinct().sorted(Comparator.reverseOrder()).toList();
        int best = 0, run = 0, current = 0;
        LocalDate previous = null;
        for (LocalDate date : dates) {
            run = previous != null && date.equals(previous.minusDays(1)) ? run + 1 : 1;
            best = Math.max(best, run); previous = date;
        }
        LocalDate expected = dates.contains(today) ? today : today.minusDays(1);
        for (LocalDate date : dates) {
            if (!date.equals(expected)) break;
            current++; expected = expected.minusDays(1);
        }
        return new DailyChallengeStreak(current, best);
    }
}
