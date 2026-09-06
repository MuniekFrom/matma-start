package pl.matematykapodstawowka.mathhelp;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MathHelpRequest(
        @NotBlank(message = "Wpisz treść zadania.")
        @Size(max = 1000, message = "Treść zadania może mieć maksymalnie 1000 znaków.")
        String question
) {}
