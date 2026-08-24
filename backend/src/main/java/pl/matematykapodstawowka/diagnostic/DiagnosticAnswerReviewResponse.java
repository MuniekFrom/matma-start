package pl.matematykapodstawowka.diagnostic;

public record DiagnosticAnswerReviewResponse(
        int number,
        String exerciseId,
        String topicId,
        String topicTitle,
        String lessonId,
        String question,
        String submittedAnswer,
        boolean correct,
        String explanation
) {
}
