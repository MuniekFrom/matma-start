package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MultiStepStoryProblemSolverTest {
    private final MultiStepStoryProblemSolver solver = new MultiStepStoryProblemSolver();

    @Test void solvesGroupsWithAnExtraOrRemoval() {
        answer("Mama kupiła 4 paczki po 6 jogurtów i 3 pojedyncze jogurty. Ile kupiła razem?", "27");
        answer("W 6 pudełkach jest po 8 kredek. Rozdano 11 kredek. Ile zostało?", "37");
    }

    @Test void solvesTwoConsecutiveExpenses() {
        answer("Kasia miała 80 zł. Wydała 24 zł na książkę i 17 zł na zeszyty. Ile jej zostało?", "39");
    }

    @Test void comparesTwoQuantities() {
        answer("Ola ma 24 naklejki, a Jan 17. O ile więcej ma Ola?", "7");
        answer("Na jednej półce są 24 książki, a na drugiej 6. Ile razy więcej jest na pierwszej?", "4");
    }

    @Test void solvesAgeStories() {
        answer("Ola ma 11 lat, a Jan jest od niej o 3 lata starszy. Ile lat ma Jan?", "14 lat");
        answer("Ania i Bartek mają razem 26 lat. Ania jest o 4 lata starsza od Bartka. Ile lat ma Ania?", "15 lat");
        answer("Ania i Bartek mają razem 26 lat. Ania jest o 4 lata starsza od Bartka. Ile lat ma Bartek?", "11 lat");
    }

    @Test void translatesNumberRelationsIntoEquations() {
        answer("Suma pewnej liczby i jej trzykrotności wynosi 52. Oblicz tę liczbę.", "13");
    }

    @Test void splitsATotalUsingAMultiplicativeRelation() {
        answer("Na trzynaste urodziny Asi przyszło 21 osób. Wśród gości było 2 razy więcej koleżanek niż kolegów. Ile było koleżanek, a ilu kolegów?", "14 koleżanek i 7 kolegów");
        answer("W klasie jest 28 uczniów. Dziewcząt jest 3 razy więcej niż chłopców. Ile jest dziewcząt, a ilu chłopców?", "21 dziewcząt i 7 chłopców");
        answer("Łącznie jest 45 kulek. Czerwonych jest 4 razy tyle co niebieskich. Ile jest czerwonych, a ile niebieskich?", "36 czerwonych i 9 niebieskich");
    }
    @Test void solvesRectangleStoryWithTwoConditions() {
        answer("Jeden bok prostokąta jest o 3 cm dłuższy od drugiego, a obwód wynosi 30 cm. Oblicz długości boków.", "6 cm i 9 cm");
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
