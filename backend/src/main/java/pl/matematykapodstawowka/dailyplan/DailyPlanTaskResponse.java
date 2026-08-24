package pl.matematykapodstawowka.dailyplan;

import java.time.LocalDate;

public record DailyPlanTaskResponse(
        int number,
        String exerciseId,
        String topicId,
        String topicTitle,
        String lessonId,
        String lessonTitle,
        int exerciseNumber,
        String source,
        String sourceLabel,
        String reason,
        String instruction,
        String question,
        String difficulty,
        String answerType,
        Integer reviewIntervalDays,
        LocalDate nextReviewDate,
        boolean completed,
        boolean correctToday
) {
}
