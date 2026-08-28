package pl.matematykapodstawowka.progress;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.HashSet;
import java.util.List;

public record LessonCompletionRequest(
        @NotBlank(message = "Podaj tryb ćwiczeń")
        @Pattern(regexp = "ADAPTIVE|EASY|MEDIUM|HARD", message = "Nieprawidłowy tryb ćwiczeń")
        String difficultyMode,

        @Min(value = 1, message = "Sesja musi zawierać co najmniej jedno ćwiczenie")
        @Max(value = 100, message = "Sesja zawiera zbyt wiele ćwiczeń")
        int totalExercises,

        @Min(value = 0, message = "Wynik nie może być ujemny")
        int correctAnswers,

        @Min(value = 0, message = "Wynik nie może być ujemny")
        int firstTryAnswers,

        @Min(value = 0, message = "Wynik nie może być ujemny")
        int assistedAnswers,

        @Min(value = 0, message = "Wynik nie może być ujemny")
        int reviewAnswers,

        @Size(max = 10, message = "Sesja zawiera zbyt wiele identyfikatorów ćwiczeń")
        List<@NotBlank(message = "Identyfikator ćwiczenia nie może być pusty") String> exerciseIds
) {
    @AssertTrue(message = "Podsumowanie sesji jest niespójne")
    public boolean isSummaryValid() {
        return correctAnswers <= totalExercises
                && firstTryAnswers + assistedAnswers == correctAnswers
                && correctAnswers + reviewAnswers <= totalExercises
                && (exerciseIds == null || exerciseIds.isEmpty()
                    || (exerciseIds.size() == totalExercises
                        && new HashSet<>(exerciseIds).size() == exerciseIds.size()));
    }
}
