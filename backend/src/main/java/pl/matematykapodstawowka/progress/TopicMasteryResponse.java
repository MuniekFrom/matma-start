package pl.matematykapodstawowka.progress;

import java.time.Instant;

public record TopicMasteryResponse(
        String topicId,
        String topicTitle,
        int gradeNumber,
        String status,
        int masteryScore,
        int completedLessons,
        int totalLessons,
        Instant lastPracticedAt
) {
}
