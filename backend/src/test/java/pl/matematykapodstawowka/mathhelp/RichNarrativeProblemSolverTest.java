package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RichNarrativeProblemSolverTest {
    private final RichNarrativeProblemSolver solver = new RichNarrativeProblemSolver();

    @Test
    void explainsSeveralInventoryChangesAndAnswersTheQuestion() {
        MathHelpSolution result = solver.solve(
                "W bibliotece było 125 książek. Wypożyczono 37, a następnie zwrócono 12. Ile książek jest teraz?"
        );

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("Jest 100 książek.");
        assertThat(result.steps()).anyMatch(step -> step.contains("125 − 37 = 88"));
        assertThat(result.steps()).anyMatch(step -> step.contains("88 + 12 = 100"));
    }

    @Test
    void solvesTwoGroupsWithAnAdditiveDifference() {
        MathHelpSolution result = solver.solve(
                "W klasie jest 26 uczniów. Dziewcząt jest o 4 więcej niż chłopców. Ile jest dziewcząt i chłopców?"
        );

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("15 dziewcząt i 11 chłopców.");
    }

    @Test
    void solvesFractionOfClassAndNamesTheRequestedGroup() {
        MathHelpSolution result = solver.solve(
                "W klasie jest 24 uczniów, a 3/8 to dziewczynki. Ilu jest chłopców?"
        );

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("Jest 15 chłopców.");
    }

    @Test
    void sumsDifferentCategoriesAsACompleteSentence() {
        MathHelpSolution result = solver.solve(
                "W pudełku jest 5 czerwonych, 3 niebieskie i 2 zielone klocki. Ile klocków jest razem?"
        );

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("Razem jest 10 klocków.");
    }

    @Test
    void calculatesCostOfSeveralProductTypes() {
        MathHelpSolution result = solver.solve(
                "Kupiono 3 zeszyty po 4 zł i 2 długopisy po 5 zł. Ile zapłacono razem?"
        );

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("Łącznie trzeba zapłacić 22 zł.");
    }

    @Test
    void calculatesSpeedFromDistanceAndTime() {
        MathHelpSolution result = solver.solve(
                "Rowerzysta przejechał 36 km w 2 godziny. Z jaką prędkością jechał?"
        );

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("Średnia prędkość wynosi 18 km/h.");
    }
}
