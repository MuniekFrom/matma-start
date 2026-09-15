package pl.matematykapodstawowka.dailychallenge;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
public record DailyChallengeResponse(
        LocalDate date, Instant nextRefreshAt, Integer gradeNumber, boolean requiresGrade,
        boolean completed, int currentStreak, int bestStreak, List<LocalDate> recentCompletedDates,
        Task task, String explanation
) {
    public record Task(String exerciseId, String lessonId, String lessonTitle, String instruction,
                       String question, String hint, String difficulty) {}
}
