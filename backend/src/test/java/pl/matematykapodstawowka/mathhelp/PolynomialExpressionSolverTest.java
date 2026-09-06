package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PolynomialExpressionSolverTest {
    private final PolynomialExpressionSolver solver = new PolynomialExpressionSolver();

    @Test void reducesLikeTerms() {
        answer("Uprość 5x + 3x - 2", "8x - 2");
        answer("Zredukuj 7x - 4 + 2x + 9", "9x + 5");
    }

    @Test void expandsBrackets() {
        answer("Uprość 3(2x - 5) - 2(x + 1)", "4x - 17");
        answer("Rozwiń 2x(x + 5) - x²", "x² + 10x");
    }

    @Test void multipliesAlgebraicSums() {
        answer("Pomnóż (x + 3)(x - 2)", "x² + x - 6");
        answer("Uprość (x - 4)^2", "x² - 8x + 16");
    }

    @Test void supportsDecimalCoefficientsAndDivisionByNumber() {
        answer("Uprość 0,5(4x + 6)", "2x + 3");
        answer("Uprość (6x - 12) / 3", "2x - 4");
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
