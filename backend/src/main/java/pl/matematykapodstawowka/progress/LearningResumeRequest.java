package pl.matematykapodstawowka.progress;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LearningResumeRequest(
        @NotBlank(message = "Podaj identyfikator ćwiczenia")
        String exerciseId,

        @Min(value = 1, message = "Numer ćwiczenia musi być dodatni")
        @Max(value = 100, message = "Numer ćwiczenia jest zbyt duży")
        int exerciseNumber,

        @Min(value = 1, message = "Sesja musi mieć co najmniej jedno ćwiczenie")
        @Max(value = 100, message = "Sesja zawiera zbyt wiele ćwiczeń")
        int totalExercises,

        @NotBlank(message = "Podaj tryb ćwiczeń")
        @Pattern(regexp = "ADAPTIVE|EASY|MEDIUM|HARD", message = "Nieprawidłowy tryb ćwiczeń")
        String difficultyMode
) {
    @AssertTrue(message = "Numer ćwiczenia nie może przekraczać długości sesji")
    public boolean isPositionValid() {
        return exerciseNumber <= totalExercises;
    }
}
