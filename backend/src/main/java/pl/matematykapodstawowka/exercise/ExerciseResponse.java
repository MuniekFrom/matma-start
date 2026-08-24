package pl.matematykapodstawowka.exercise;

public record ExerciseResponse(
        String id,
        String topicId,
        String lessonId,
        String exerciseType,
        String instruction,
        String question,
        String difficulty,
        String hint,
        String answerType
) {
}
