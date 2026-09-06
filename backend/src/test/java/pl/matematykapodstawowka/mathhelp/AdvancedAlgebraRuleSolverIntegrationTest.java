package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdvancedAlgebraRuleSolverIntegrationTest {
    private final MathProblemSolver solver = new MathProblemSolver();
    private final MathHelpSafetyValidator validator = new MathHelpSafetyValidator();

    @Test void routesNewAlgebraAndApplicationFamiliesThroughMainSolver() {
        verified("Oblicz 2^5 · 2^3 : 2^4", "2^4 = 16");
        verified("Uprość √108", "6√3");
        verified("Oblicz wartość wyrażenia 3x + 5 dla x = 4", "17");
        verified("3 kg jabłek kosztują 18 zł. Ile kosztuje 5 kg?", "30 zł");
        verified("Wynik wzrósł z 20% do 35%. O ile punktów procentowych?", "15 p.p.");
        verified("Oblicz odległość punktów A(1, 2) i B(4, 6)", "5");
    }

    private void verified(String question, String answer) {
        MathHelpSolution result = validator.verify(question, solver.solve(question));
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(answer);
    }
}
