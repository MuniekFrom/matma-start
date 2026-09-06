package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ElementaryWordProblemSolverTest {
    private final ElementaryWordProblemSolver solver = new ElementaryWordProblemSolver();

    @Test
    void solvesTheExactPenPurchaseReportedByTheUser() {
        MathHelpSolution result = solver.solve(
                "Kasia kupiła kilka takich samych długopisów za kwotę 24,90 zł. " +
                "Ile długopisów kupiła Kasia, jeżeli każdy z nich kosztował 4,15 zł?"
        );

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("6");
        assertThat(result.steps()).anyMatch(step -> step.contains("24,9 ÷ 4,15 = 6"));
    }

    @Test
    void solvesThreeDifferentPurchaseQuestionsByRolesNotNumberOrder() {
        assertAnswer("Ola zapłaciła 30 zł za jednakowe książki. Jedna książka kosztowała 5 zł. Ile książek kupiła?", "6");
        assertAnswer("Kasia kupiła 6 długopisów. Każdy kosztował 4,15 zł. Ile zapłaciła?", "24,9");
        assertAnswer("Kasia kupiła 6 długopisów za kwotę 24,90 zł. Ile wynosi cena jednego długopisu?", "4,15");
    }

    @Test
    void solvesEqualGroupVariants() {
        assertAnswer("Jest 42 cukierków. Pakujemy je po 6 cukierków. Ile paczek powstanie?", "7");
        assertAnswer("Jest 42 cukierków w 7 pudełkach. Ile cukierków jest w każdym pudełku?", "6");
        assertAnswer("W 7 pudełkach jest po 6 cukierków. Ile jest wszystkich cukierków razem?", "42");
    }

    @Test
    void solvesAdditiveAndMultiplicativeComparisons() {
        assertAnswer("Ola ma 18 naklejek, a Kasia ma o 7 więcej. Ile naklejek ma Kasia?", "25");
        assertAnswer("Ola ma 8 naklejek, a Kasia ma 3 razy tyle. Ile naklejek ma Kasia?", "24");
    }

    @Test
    void refusesImpossibleWholeItemCountInsteadOfRounding() {
        MathHelpSolution result = solver.solve(
                "Kasia zapłaciła 10 zł za jednakowe długopisy. Każdy kosztował 3 zł. Ile długopisów kupiła?"
        );

        assertThat(result.supported()).isFalse();
        assertThat(result.steps()).anyMatch(step -> step.contains("całkowitej liczby sztuk"));
    }

    @Test
    void doesNotGuessWhenRolesAreMissing() {
        assertThat(solver.solve("W zadaniu są liczby 24,90 i 4,15. Co teraz?")).isNull();
    }

    private void assertAnswer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
