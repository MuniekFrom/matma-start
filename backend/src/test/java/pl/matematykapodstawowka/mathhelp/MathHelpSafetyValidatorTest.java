package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MathHelpSafetyValidatorTest {
    private final MathProblemSolver solver = new MathProblemSolver();
    private final MathHelpSafetyValidator validator = new MathHelpSafetyValidator();

    @Test
    void acceptsVerifiedBasketAnswer() {
        String question = """
                Do 10 pustych koszy włożono jabłka i pomarańcze, łącznie 400 sztuk tych owoców.
                W każdym koszu łączna liczba owoców jest taka sama, a liczba jabłek jest o 6 większa
                od liczby pomarańczy. Ile sztuk jabłek jest łącznie? A) 210 B) 230 C) 240 D) 260
                """;

        MathHelpSolution result = validator.verify(question, solver.solve(question));

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("B) 230");
    }

    @Test
    void rejectsChoiceThatDoesNotExistInQuestion() {
        String question = "Ile wynosi 20% z 50? A) 5 B) 10 C) 15 D) 20";
        MathHelpSolution fabricated = new MathHelpSolution(
                "PROCENTY", "Procent", List.of("Krok pierwszy.", "Krok drugi."),
                "A) 999", "Podobne zadanie", true
        );

        MathHelpSolution result = validator.verify(question, fabricated);

        assertThat(result.supported()).isFalse();
        assertThat(result.topic()).isEqualTo("OUT_OF_SCOPE");
    }

    @Test
    void rejectsMultipleChoiceResultWithoutOptionLabel() {
        String question = "Oblicz wynik. A) 10 B) 20 C) 30 D) 40";
        MathHelpSolution fabricated = new MathHelpSolution(
                "DZIAŁANIA", "Wynik", List.of("Krok pierwszy.", "Krok drugi."),
                "20", "Podobne zadanie", true
        );

        assertThat(validator.verify(question, fabricated).supported()).isFalse();
    }

    @Test
    void rejectsAnswerWithoutEnoughExplanation() {
        MathHelpSolution fabricated = new MathHelpSolution(
                "DZIAŁANIA", "Wynik", List.of("Tylko jeden krok."),
                "14", "Podobne zadanie", true
        );

        assertThat(validator.verify("Oblicz 2 + 3 * 4", fabricated).supported()).isFalse();
    }

    @Test
    void acceptsCorrectOrderOfOperations() {
        String question = "Oblicz 2 + 3 * 4";

        MathHelpSolution result = validator.verify(question, solver.solve(question));

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("14");
    }

    @Test
    void acceptsWrittenCalculationWithSpacedMultiplicationDot() {
        String question = "Rozwiąż przykład 2 . 5 + 6 =";

        MathHelpSolution result = validator.verify(question, solver.solve(question));

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("16");
    }

    @Test
    void acceptsClearWordOperationEvenWhenQuestionRepeatsTheResult() {
        String question = "Suma liczb 12 i 5 wynosi 17.";

        MathHelpSolution result = validator.verify(question, solver.solve(question));

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("17");
    }

    @Test
    void acceptsVerifiedCoinAffordabilityProblem() {
        String question = "Zosia dostała od mamy 3 monety po 1 zł i 2 monety po 2 zł. "
                + "Czy wystarczy jej pieniędzy na kredki, które kosztują 8 zł?";

        MathHelpSolution result = validator.verify(question, solver.solve(question));

        assertThat(result.supported()).isTrue();
        assertThat(result.topic()).isEqualTo("PIENIĄDZE");
        assertThat(result.answer()).isEqualTo("Nie. Ma łącznie 7 zł, więc brakuje 1 zł.");
    }
}
