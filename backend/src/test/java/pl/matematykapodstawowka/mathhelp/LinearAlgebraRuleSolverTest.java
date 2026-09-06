package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LinearAlgebraRuleSolverTest {
    private final LinearAlgebraRuleSolver solver = new LinearAlgebraRuleSolver();

    @Test void solvesEquationsWithParentheses() {
        answer("Rozwiąż równanie 3(x - 2) = 2x + 5", "x = 11");
        answer("Rozwiąż równanie 4(x - 2) = 12", "x = 5");
    }

    @Test void solvesEquationsWithFractionsExactly() {
        answer("Rozwiąż równanie x/3 + 1/2 = 5/6", "x = 1");
        answer("Rozwiąż równanie x/2 + 1 = x/3 + 3", "x = 12");
    }

    @Test void handlesDecimalCoefficients() {
        answer("Rozwiąż równanie 0,5x + 2 = 7", "x = 10");
    }

    @Test void solvesFullSentenceEquationsWithDifferentVariableNames() {
        answer("Rozwiązaniem równania 6(k - 2) = -3k + 6 jest liczba:", "k = 2");
        answer("Rozwiązaniem równania 5(a + 1) = 2a + 14 jest liczba:", "a = 3");
        answer("Wyznacz y: 3(y - 4) + 2 = 2y + 7", "y = 17");
        answer("Oblicz m z równania -2(m + 3) = 4 - m", "m = -10");
        answer("Rozwiąż równanie t/2 + 1/3 = 5/6", "t = 1");
        answer("Rozwiąż równanie 7p - 4 = 3p + 20", "p = 6");
        answer("Która liczba jest rozwiązaniem równania 2(3n + 1) - 4 = 10?", "n = 2");
        answer("Rozwiąż równanie q/4 - 2 = q/8 + 1", "q = 24");
        answer("Rozwiązaniem równania 0,25b + 1 = 2 jest liczba:", "b = 4");
        answer("Znajdź c, jeżeli 3 - (c - 2) = 9", "c = -4");
        answer("Rozwiązaniem równania 6(k - 2) = -3k + 6 jest liczba: A) 1 B) 2 C) 3 D) 4", "B) k = 2");
        answer("Rozwiązaniem równania 3(x + 2) - 6 = x - 1 jest jaka liczba?", "x = -1/2");
    }

    @Test void explainsThatAnEquationWithoutEqualsSignIsIncomplete() {
        String question = "Rozwiązaniem równania 3(x + 2) - 6 - (x - 1) jest jaka liczba?";

        MathHelpSolution result = solver.solve(question);

        assertThat(result).isNotNull();
        assertThat(result.supported()).isFalse();
        assertThat(result.title()).isEqualTo("W równaniu brakuje znaku równości");
        assertThat(result.answer()).contains("2x + 1").contains("nie ma jednego rozwiązania");
        assertThat(result.similarQuestion()).contains("=");
    }

    @Test void reducesLikeTermsAndParentheses() {
        answer("Uprość wyrażenie 3x + 5x - 2 + 7", "8x + 5");
        answer("Zredukuj wyrażenie 2(x + 3) - x + 4", "x + 10");
    }

    @Test void rejectsNonLinearAndContradictoryEquations() {
        assertThat(solver.solve("Rozwiąż równanie x*x = 9")).isNull();
        assertThat(solver.solve("Rozwiąż równanie x + 2 = x + 3")).isNull();
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
