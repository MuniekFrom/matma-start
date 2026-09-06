package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MathProblemSolverTest {
    private final MathProblemSolver solver = new MathProblemSolver();

    @Test
    void recognizesNaturalPercentageQuestion() {
        MathHelpSolution result = solver.solve("Ile to 20% z liczby 50?");

        assertThat(result.supported()).isTrue();
        assertThat(result.topic()).isEqualTo("PROCENTY");
        assertThat(result.answer()).isEqualTo("10");
        assertThat(result.steps()).hasSizeGreaterThanOrEqualTo(3);
    }

    @Test
    void recognizesDiscountMultipleChoiceWithVariables() {
        String question = """
                W pewnej hodowli rasowy kocur kosztuje x złotych, a rasowa kotka kosztuje y złotych.
                Janek kupił rasowego kocura ze zniżką 40% oraz rasową kotkę ze zniżką 20%.
                Które wyrażenie poprawnie opisuje, ile zapłacił?
                A) 0,4x + 0,2y
                B) 0,2x + 0,4y
                C) 0,8x + 0,6y
                D) 0,6x + 0,8y
                """;

        MathHelpSolution result = solver.solve(question);

        assertThat(result.supported()).isTrue();
        assertThat(result.topic()).isEqualTo("PROCENTY I WYRAŻENIA");
        assertThat(result.answer()).isEqualTo("D) 0,6x + 0,8y");
        assertThat(result.steps()).anyMatch(step -> step.contains("100% − 40% = 60%"));
        assertThat(result.steps()).anyMatch(step -> step.contains("odpowiedź D"));
    }

    @Test
    void recognizesSimpleEquation() {
        MathHelpSolution result = solver.solve("Rozwiąż równanie x + 7 = 19");

        assertThat(result.supported()).isTrue();
        assertThat(result.topic()).isEqualTo("RÓWNANIA");
        assertThat(result.answer()).isEqualTo("12");
    }

    @Test
    void recognizesEquationWithCoefficientNextToX() {
        MathHelpSolution result = solver.solve("Rozwiąż równanie 3x = 18");

        assertThat(result.supported()).isTrue();
        assertThat(result.topic()).isEqualTo("RÓWNANIA");
        assertThat(result.answer()).isEqualTo("6");
    }

    @Test
    void recognizesRectangleWordProblem() {
        MathHelpSolution result = solver.solve("Prostokąt ma boki 6 cm i 4 cm. Oblicz pole.");

        assertThat(result.supported()).isTrue();
        assertThat(result.topic()).isEqualTo("GEOMETRIA");
        assertThat(result.answer()).isEqualTo("24");
    }

    @Test
    void recognizesNaturalAdditionWordProblem() {
        MathHelpSolution result = solver.solve("Kasia miała 18 naklejek i dostała 7. Ile ma teraz?");

        assertThat(result.supported()).isTrue();
        assertThat(result.topic()).isEqualTo("DZIAŁANIA");
        assertThat(result.answer()).isEqualTo("25");
    }

    @Test
    void recognizesSimpleDivisionWrittenWithColon() {
        MathHelpSolution result = solver.solve("Przykład: Oblicz 11950 : 25");

        assertThat(result.supported()).isTrue();
        assertThat(result.topic()).isEqualTo("DZIAŁANIA");
        assertThat(result.answer()).isEqualTo("478");
        assertThat(result.steps()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void recognizesEqualBasketsDifferenceProblem() {
        String question = """
                Do 10 pustych koszy włożono jabłka i pomarańcze, łącznie 400 sztuk tych owoców.
                W każdym koszu łączna liczba owoców jest taka sama oraz w każdym koszu liczba jabłek
                jest o 6 większa od liczby pomarańczy. Ile sztuk jabłek jest łącznie w tych 10 koszach?
                Wybierz właściwą odpowiedź spośród podanych.
                A) 210
                B) 230
                C) 240
                D) 260
                """;

        MathHelpSolution result = solver.solve(question);

        assertThat(result.supported()).isTrue();
        assertThat(result.topic()).isEqualTo("ZADANIA TEKSTOWE I RÓWNANIA");
        assertThat(result.answer()).isEqualTo("B) 230");
        assertThat(result.steps()).anyMatch(step -> step.contains("400 ÷ 10 = 40"));
        assertThat(result.steps()).anyMatch(step -> step.contains("odpowiedź B"));
    }

    @Test
    void doesNotGuessAnOperationFromSeveralUnrelatedNumbers() {
        MathHelpSolution result = solver.solve("W treści pojawiają się liczby 10, 400 i 6, ale nie podano zależności między nimi.");

        assertThat(result.supported()).isFalse();
        assertThat(result.answer()).doesNotContain("410");
    }

    @Test
    void respectsOrderOfOperations() {
        MathHelpSolution result = solver.solve("Oblicz 2 + 3 * 4");

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("14");
        assertThat(result.steps()).anyMatch(step -> step.contains("3 · 4 = 12"));

    }

    @Test
    void recognizesSpacedDotAsMultiplicationInAnIncompleteWrittenCalculation() {
        MathHelpSolution result = solver.solve("Rozwiąż przykład 2 . 5 + 6 =");

        assertThat(result.supported()).isTrue();
        assertThat(result.title()).isEqualTo("Wyrażenie z kolejnością działań");
        assertThat(result.answer()).isEqualTo("16");
        assertThat(result.steps()).anyMatch(step -> step.contains("2 · 5 = 10"));
    }

    @Test
    void respectsParentheses() {
        MathHelpSolution result = solver.solve("Oblicz (2 + 3) * 4");

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("20");
        assertThat(result.steps()).anyMatch(step -> step.contains("2 + 3 = 5"));
    }

    @Test
    void rejectsDivisionByZeroInsteadOfReturningWrongAnswer() {
        MathHelpSolution result = solver.solve("Oblicz 12 / 0 + 4");

        assertThat(result.supported()).isFalse();
    }

    @Test
    void doesNotPretendToSolveUnrelatedRequest() {
        MathHelpSolution result = solver.solve("Napisz mi opowiadanie o wakacjach");

        assertThat(result.supported()).isFalse();
        assertThat(result.topic()).isEqualTo("OUT_OF_SCOPE");
    }

    @Test
    void routesNarrativeFractionQuestionBeforeGenericFractionSimplification() {
        MathHelpSolution result = solver.solve(
                "W klasie jest 24 uczniów, a 3/8 to dziewczynki. Ilu jest chłopców?"
        );

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("Jest 15 chłopców.");
    }

    @Test
    void routesNarrativeInventoryQuestionToACompleteSentence() {
        MathHelpSolution result = solver.solve(
                "W bibliotece było 125 książek. Wypożyczono 37, a następnie zwrócono 12. Ile książek jest teraz?"
        );

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("Jest 100 książek.");
    }}
