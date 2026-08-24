package pl.matematykapodstawowka.diagnostic;

public record DiagnosticTopicResultResponse(
        String topicId,
        String topicTitle,
        String status,
        int masteryScore,
        int correctAnswers,
        int totalQuestions,
        String confidence,
        String recommendedLessonId,
        String recommendedLessonTitle
) {
}
