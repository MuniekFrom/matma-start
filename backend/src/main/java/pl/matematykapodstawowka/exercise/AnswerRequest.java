package pl.matematykapodstawowka.exercise;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record AnswerRequest(
        @NotBlank(message = "Odpowiedź nie może być pusta") String answer,
        @Min(value = 1, message = "Numer próby musi być dodatni")
        @Max(value = 20, message = "Numer próby jest zbyt duży")
        Integer attemptNumber,
        Boolean hintUsed,
        Boolean solutionRevealed
) {
    public int effectiveAttemptNumber() {
        return attemptNumber == null ? 1 : attemptNumber;
    }

    public boolean effectiveHintUsed() {
        return Boolean.TRUE.equals(hintUsed);
    }

    public boolean effectiveSolutionRevealed() {
        return Boolean.TRUE.equals(solutionRevealed);
    }
}
