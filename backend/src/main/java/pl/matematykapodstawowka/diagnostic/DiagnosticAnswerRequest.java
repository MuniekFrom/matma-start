package pl.matematykapodstawowka.diagnostic;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DiagnosticAnswerRequest(
        @NotBlank(message = "Brakuje identyfikatora zadania")
        String exerciseId,
        @NotNull(message = "Odpowiedź nie może być pusta")
        @Size(max = 500, message = "Odpowiedź jest zbyt długa")
        String answer
) {
}
