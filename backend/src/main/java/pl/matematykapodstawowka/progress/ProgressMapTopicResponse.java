package pl.matematykapodstawowka.progress;

import java.util.List;

public record ProgressMapTopicResponse(
        String topicId,
        String topicTitle,
        int topicNumber,
        String status,
        int masteryScore,
        int completedLessons,
        int totalLessons,
        Integer bestTestScorePercent,
        List<ProgressMapLessonResponse> lessons
) {
}
