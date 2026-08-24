package pl.matematykapodstawowka.progress;

import pl.matematykapodstawowka.points.LearningRewardResponse;

import java.time.Instant;

public record TopicResultItemResponse(
        String topicId,
        String topicTitle,
        int gradeNumber,
        int bestScorePercent,
        String medal,
        int attempts,
        Instant updatedAt,
        LearningRewardResponse reward
) {
}
