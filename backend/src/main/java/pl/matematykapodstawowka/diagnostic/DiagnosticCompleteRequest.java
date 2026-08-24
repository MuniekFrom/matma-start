package pl.matematykapodstawowka.diagnostic;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record DiagnosticCompleteRequest(
        @NotNull(message = "Prześlij odpowiedzi")
        @Size(min = 1, max = 45, message = "Nieprawidłowa liczba odpowiedzi")
        List<@Valid DiagnosticAnswerRequest> answers
) {
}
