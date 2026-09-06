package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SolutionAttemptEvaluatorTest {
    private final SolutionAttemptEvaluator evaluator = new SolutionAttemptEvaluator();

    @Test
    void acceptsNumericResultAtTheEndOfStudentsWork() {
        MathHelpAttemptResponse response = evaluator.evaluate("25", List.of("Dodaję 18 + 7."), "18 + 7 = 25");
        assertThat(response.status()).isEqualTo("CORRECT");
    }

    @Test
    void acceptsCorrectMultipleChoiceLetter() {
        MathHelpAttemptResponse response = evaluator.evaluate("B) 230", List.of("Układam równanie."), "B) ponieważ wychodzi 230");
        assertThat(response.status()).isEqualTo("CORRECT");
    }

    @Test
    void asksForMissingUnitWithoutRejectingTheCalculation() {
        MathHelpAttemptResponse response = evaluator.evaluate("45 cm²", List.of("Mnożę boki."), "9 * 5 = 45");
        assertThat(response.status()).isEqualTo("ALMOST");
        assertThat(response.message()).contains("jednostkę");
    }

    @Test
    void pointsBackToFirstVerifiedStepAfterWrongResult() {
        MathHelpAttemptResponse response = evaluator.evaluate("42", List.of("Najpierw mnożę 6 · 7."), "6 + 7 = 13");
        assertThat(response.status()).isEqualTo("INCORRECT");
        assertThat(response.nextHint()).contains("Najpierw mnożę");
    }
}
