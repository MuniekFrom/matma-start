package pl.matematykapodstawowka.admin.content;

import java.util.List;

public record AdminExerciseResponse(
        String id,
        String topicId,
        String lessonId,
        int sortOrder,
        String exerciseType,
        String instruction,
        String question,
        String difficulty,
        String hint,
        List<String> acceptedAnswers,
        String explanation,
        String qualityStatus,
        boolean qualityComplete,
        List<String> qualityIssues
) {
}
