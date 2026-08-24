package pl.matematykapodstawowka.diagnostic;

public record DiagnosticQuestionResponse(
        int number,
        String exerciseId,
        String topicId,
        String topicTitle,
        String instruction,
        String question,
        String difficulty,
        String answerType
) {
}
