package pl.matematykapodstawowka.progress;

import java.util.List;

public record ProgressMapResponse(
        int gradeNumber,
        int progressPercent,
        int completedLessons,
        int totalLessons,
        int notStartedLessons,
        int learningLessons,
        int reviewLessons,
        int masteredLessons,
        int expertLessons,
        String recommendedTopicId,
        String recommendedLessonId,
        String recommendedLessonTitle,
        String recommendation,
        List<ProgressMapTopicResponse> topics
) {
}
