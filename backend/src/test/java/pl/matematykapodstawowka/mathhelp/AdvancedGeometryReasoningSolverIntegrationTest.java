package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdvancedGeometryReasoningSolverIntegrationTest {
    private final MathProblemSolver solver = new MathProblemSolver();
    private final MathHelpSafetyValidator validator = new MathHelpSafetyValidator();

    @Test void routesTextOnlyGeometryBeforeMoreGeneralRules() {
        verified("Przeciwprostokątna ma 13 cm, a jedna przyprostokątna 5 cm. Oblicz drugą przyprostokątną.", "12");
        verified("W trójkącie 45°-45°-90° przyprostokątna ma 7 cm. Oblicz przeciwprostokątną.", "7√2");
        verified("Czy boki 2, 3 i 6 mogą tworzyć trójkąt?", "Nie");
    }

    private void verified(String question, String answer) {
        MathHelpSolution result = validator.verify(question, solver.solve(question));
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(answer);
    }
}
