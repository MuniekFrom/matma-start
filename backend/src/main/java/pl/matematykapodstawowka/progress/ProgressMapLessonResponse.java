package pl.matematykapodstawowka.progress;

import java.time.Instant;

public record ProgressMapLessonResponse(
        String lessonId,
        String lessonTitle,
        int lessonNumber,
        String status,
        int bestScorePercent,
        int sessionsCompleted,
        Instant lastPracticedAt
) {
}
