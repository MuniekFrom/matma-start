package pl.matematykapodstawowka.progress;

import pl.matematykapodstawowka.points.LearningRewardResponse;

import java.time.Instant;

public record LessonProgressItemResponse(
        String lessonId,
        String lessonTitle,
        String topicId,
        String latestDifficultyMode,
        int bestScorePercent,
        int sessionsCompleted,
        Instant updatedAt,
        LearningRewardResponse reward
) {
}
