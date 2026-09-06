package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdvancedNumberConceptSolverTest {
    private final AdvancedNumberConceptSolver solver = new AdvancedNumberConceptSolver();

    @Test void handlesSignedNumberConcepts() {
        answer("Podaj liczbę przeciwną do -12", "12");
        answer("Oblicz wartość bezwzględną liczby -17", "17");
        answer("Jaka jest odległość -5 od zera?", "5");
    }

    @Test void handlesPlaceValueAndDivisionWithRemainder() {
        answer("Jaką wartość ma cyfra 5 w liczbie 4582?", "500");
        answer("Podziel 157 przez 12 z resztą", "13 r. 1");
    }

    @Test void comparesDecimalNumbers() {
        answer("Porównaj 0,75 i 0,8", "0,75 < 0,8");
        answer("Porównaj -3 i -7", "-3 > -7");
    }

    @Test void convertsBetweenPercentFractionsAndDecimals() {
        answer("Zamień 25% na ułamek zwykły", "1/4");
        answer("Zamień 3/5 na procent", "60%");
        answer("Zamień 0,35 na procent", "35%");
    }

    @Test void solvesMissingPercentQuantities() {
        answer("Jaki procent liczby 80 stanowi 20?", "25%");
        answer("20% pewnej liczby wynosi 30", "150");
    }

    @Test void producesExactPeriodicDecimalNotation() {
        answer("Zapisz 1/3 jako rozwinięcie dziesiętne", "0,(3)");
        answer("Zapisz 7/12 jako rozwinięcie dziesiętne", "0,58(3)");
    }

    @Test void continuesGeometricSequences() {
        answer("Uzupełnij ciąg: 2, 6, 18, 54, ?", "162");
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
