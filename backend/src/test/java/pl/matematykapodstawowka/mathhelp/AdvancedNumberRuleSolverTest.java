package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdvancedNumberRuleSolverTest {
    private final AdvancedNumberRuleSolver solver = new AdvancedNumberRuleSolver();

    @Test void roundsAtDifferentPlaces() {
        answer("Zaokrąglij 3476 do setek", "3500");
        answer("Zaokrąglij 12,346 do części setnych", "12,35");
    }

    @Test void handlesPrimeProperties() {
        answer("Rozłóż 180 na czynniki pierwsze", "2 · 2 · 3 · 3 · 5");
        answer("Wypisz wszystkie dzielniki liczby 12", "1, 2, 3, 4, 6, 12");
        answer("Czy 97 jest liczbą pierwszą?", "tak");
        answer("Czy 91 jest liczbą pierwszą?", "nie");
    }

    @Test void convertsMixedAndImproperFractions() {
        answer("Zamień 2 3/4 na ułamek niewłaściwy", "11/4");
        answer("Zamień 17/5 na liczbę mieszaną", "3 2/5");
    }

    @Test void convertsDecimalAndCommonFractions() {
        answer("Zamień 0,375 na ułamek zwykły", "3/8");
        answer("Zamień 7/20 na ułamek dziesiętny", "0,35");
    }

    @Test void comparesFractionsExactly() {
        answer("Porównaj 3/4 i 5/8", "3/4 > 5/8");
    }

    @Test void calculatesElapsedTimeAlsoAcrossMidnight() {
        answer("Ile czasu minęło od 8:35 do 11:10?", "2 h 35 min");
        answer("Jak długo trwało od 23:30 do 1:15?", "1 h 45 min");
    }

    @Test void handlesScientificNotationInBothDirections() {
        answer("Zapisz 4500000 w notacji wykładniczej", "4,5 · 10^6");
        answer("Zapisz dziesiętnie 3,2 · 10^5", "320000");
    }

    @Test void convertsAreaAndVolumeUnitsWithPoweredFactor() {
        answer("2 m² to cm²", "20000 cm²");
        answer("3 m3 to cm3", "3000000 cm³");
    }

    @Test void ignoresUnclearRequests() {
        assertThat(solver.solve("Mam liczby 12 i 35. Co dalej?")).isNull();
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
