package pl.matematykapodstawowka.mathhelp;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MathHelpAttemptRequest(
        @NotBlank(message = "Wpisz swoje obliczenia albo odpowiedź.")
        @Size(max = 2000, message = "Rozwiązanie może mieć maksymalnie 2000 znaków.")
        String attempt
) {}
