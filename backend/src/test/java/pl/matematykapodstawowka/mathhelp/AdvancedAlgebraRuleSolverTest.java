package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdvancedAlgebraRuleSolverTest {
    private final AdvancedAlgebraRuleSolver solver = new AdvancedAlgebraRuleSolver();

    @Test void appliesPowerLawsForTheSameBase() {
        answer("Oblicz 2^5 · 2^3 : 2^4", "2^4 = 16");
    }

    @Test void simplifiesSquareRoots() {
        answer("Uprość √108", "6√3");
        answer("Uprość pierwiastek kwadratowy z 144", "12");
    }

    @Test void substitutesValuesIntoAlgebraicExpressions() {
        answer("Oblicz wartość wyrażenia 3x + 5 dla x = 4", "17");
        answer("Wyznacz wartość wyrażenia 2*(x - 3) dla x = 8", "10");
    }

    @Test void calculatesPricesUsingDirectProportion() {
        answer("3 kg jabłek kosztują 18 zł. Ile kosztuje 5 kg?", "30 zł");
    }

    @Test void distinguishesPercentagePointsFromPercentChange() {
        answer("Wynik wzrósł z 20% do 35%. O ile punktów procentowych?", "15 p.p.");
    }

    @Test void calculatesDistanceInCoordinateSystem() {
        answer("Oblicz odległość punktów A(1, 2) i B(4, 6)", "5");
        answer("Oblicz odległość punktów A(0, 0) i B(1, 1)", "√2");
    }

    @Test void doesNotGuessWhenDataIsIncomplete() {
        assertThat(solver.solve("Oblicz wartość pewnego wyrażenia dla x")).isNull();
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
