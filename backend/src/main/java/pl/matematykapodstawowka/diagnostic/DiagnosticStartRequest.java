package pl.matematykapodstawowka.diagnostic;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record DiagnosticStartRequest(
        @Min(value = 1, message = "Wybierz klasę od 1 do 8")
        @Max(value = 8, message = "Wybierz klasę od 1 do 8")
        int gradeNumber,
        int questionCount
) {
    @AssertTrue(message = "Wybierz diagnozę na 18, 30 albo 45 pytań")
    public boolean isQuestionCountSupported() {
        return questionCount == 18 || questionCount == 30 || questionCount == 45;
    }
}
