package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LinearAlgebraRuleSolverIntegrationTest {
    private final MathProblemSolver solver = new MathProblemSolver();
    private final MathHelpSafetyValidator validator = new MathHelpSafetyValidator();

    @Test void routesExactLinearAlgebraThroughMainSolver() {
        verified("Rozwiąż równanie 3(x - 2) = 2x + 5", "x = 11");
        verified("Rozwiąż równanie x/3 + 1/2 = 5/6", "x = 1");
        verified("Uprość wyrażenie 3x + 5x - 2 + 7", "8x + 5");
        verified("Rozwiązaniem równania 6(k - 2) = -3k + 6 jest liczba:", "k = 2");
        verified("Wyznacz y: 3(y - 4) + 2 = 2y + 7", "y = 17");
        verified("Rozwiązaniem równania 3(x + 2) - 6 = x - 1 jest jaka liczba?", "x = -1/2");
    }

    @Test void returnsPreciseGuidanceForAnIncompleteEquation() {
        String question = "Rozwiązaniem równania 3(x + 2) - 6 - (x - 1) jest jaka liczba?";

        MathHelpSolution result = validator.verify(question, solver.solve(question));

        assertThat(result).isNotNull();
        assertThat(result.supported()).isFalse();
        assertThat(result.title()).isEqualTo("W równaniu brakuje znaku równości");
        assertThat(result.answer()).contains("2x + 1");
    }

    private void verified(String question, String answer) {
        MathHelpSolution result = validator.verify(question, solver.solve(question));
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(answer);
    }
}
