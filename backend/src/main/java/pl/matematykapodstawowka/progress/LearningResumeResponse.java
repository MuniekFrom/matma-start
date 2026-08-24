package pl.matematykapodstawowka.progress;

import java.time.Instant;

public record LearningResumeResponse(
        String lessonId,
        String lessonTitle,
        String topicId,
        String exerciseId,
        int exerciseNumber,
        int totalExercises,
        String difficultyMode,
        Instant updatedAt
) {
}
