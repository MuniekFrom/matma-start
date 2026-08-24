package pl.matematykapodstawowka.mistakebook;

import java.time.Instant;

public record MistakeNotebookEntryResponse(
        long id,
        int gradeNumber,
        String topicId,
        String topicTitle,
        String lessonId,
        String lessonTitle,
        String exerciseId,
        String instruction,
        String question,
        String difficulty,
        String answerType,
        String submittedAnswer,
        String correctAnswer,
        String mistakeExplanation,
        String solutionExplanation,
        int mistakeCount,
        String source,
        Instant firstMistakeAt,
        Instant lastMistakeAt,
        boolean resolved,
        Instant resolvedAt,
        String similarExerciseId,
        String similarLessonId,
        Integer similarExerciseNumber
) {
}
