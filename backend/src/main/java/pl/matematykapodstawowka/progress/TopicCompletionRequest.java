package pl.matematykapodstawowka.progress;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record TopicCompletionRequest(
        @Min(value = 1, message = "Test musi zawierać co najmniej jedno zadanie")
        @Max(value = 100, message = "Test zawiera zbyt wiele zadań")
        int totalExercises,

        @Min(value = 0, message = "Wynik nie może być ujemny")
        int correctAnswers
) {
    @AssertTrue(message = "Wynik testu jest niespójny")
    public boolean isSummaryValid() {
        return correctAnswers <= totalExercises;
    }
}
