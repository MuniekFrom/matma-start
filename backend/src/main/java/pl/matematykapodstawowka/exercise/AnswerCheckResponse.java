package pl.matematykapodstawowka.exercise;

public record AnswerCheckResponse(
        String exerciseId,
        boolean correct,
        String message,
        String explanation
) {
}
