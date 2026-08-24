package pl.matematykapodstawowka.progress;

import java.util.List;

public record LearningStreakResponse(
        int currentStreak,
        int longestStreak,
        boolean activeToday,
        int todayExerciseAttempts,
        List<ActivityDayResponse> recentDays
) {
}
