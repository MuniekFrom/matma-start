package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExpandedMathProblemSolverIntegrationTest {
    private final MathProblemSolver solver = new MathProblemSolver();
    private final MathHelpSafetyValidator validator = new MathHelpSafetyValidator();

    @Test void routesElementaryAndAdvancedFamiliesThroughMainSolver() {
        verified("Kasia kupiła długopisy za kwotę 24,90 zł. Każdy kosztował 4,15 zł. Ile długopisów kupiła?", "6");
        verified("Rozłóż 180 na czynniki pierwsze", "2 · 2 · 3 · 3 · 5");
        verified("Oblicz pole trójkąta o podstawie 8 cm i wysokości 5 cm", "20");
        verified("Rozwiąż równanie 5x + 3 = 2x + 18", "x = 5");
        verified("Jakie jest prawdopodobieństwo wyrzucenia liczby parzystej w rzucie kostką?", "1/2");
    }

    @Test void safelyAttachesAChoiceLabel() {
        String question = "Zaokrąglij 3476 do setek. A) 3400 B) 3500 C) 3480 D) 3000";
        MathHelpSolution result = validator.verify(question, solver.solve(question));

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("B) 3500");
    }

    @Test void rejectsChoiceQuestionWhenCalculatedAnswerIsMissing() {
        String question = "Zaokrąglij 3476 do setek. A) 3400 B) 3600 C) 3480 D) 3000";
        MathHelpSolution result = validator.verify(question, solver.solve(question));

        assertThat(result.supported()).isFalse();
    }

    private void verified(String question, String answer) {
        MathHelpSolution result = validator.verify(question, solver.solve(question));
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(answer);
    }
}
