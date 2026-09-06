package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CurriculumRuleSolverTest {
    private final CurriculumRuleSolver solver = new CurriculumRuleSolver();

    @Test
    void readsRomanNumeralFromUserExample() {
        assertAnswer("MCMXCV ile to w liczbie? To jest rzymski zapis.", "1995");
    }

    @Test
    void writesRomanNumeral() {
        assertAnswer("Zapisz liczbę 49 znakami rzymskimi.", "XLIX");
    }

    @Test
    void convertsUnits() {
        assertAnswer("Zamień: 3 km to m", "3000 m");
        assertAnswer("Zamień: 2500 g to kg", "2,5 kg");
        assertAnswer("Zamień: 2 h to min", "120 min");
    }

    @Test
    void calculatesGcdLcmAndDivisibility() {
        assertAnswer("Oblicz NWD liczb 36 i 48", "12");
        assertAnswer("Oblicz NWW liczb 12 i 18", "36");
        assertAnswer("Czy 735 jest podzielne przez 5?", "Tak");
    }

    @Test
    void calculatesReversePercentageAndPercentageChange() {
        assertAnswer("Po obniżce o 20% cena wynosi 240 zł. Jaka była wcześniej?", "300");
        assertAnswer("Wartość wzrosła z 120 do 150. O ile procent?", "25%");
    }

    @Test
    void dividesInRatio() {
        assertAnswer("Podziel 560 w stosunku 3:5. Podaj mniejszą część.", "210");
    }

    @Test
    void calculatesDistanceSpeedAndTime() {
        assertAnswer("Samochód jedzie z prędkością 60 km/h przez 3 h. Jaką drogę pokona?", "180 km");
        assertAnswer("Rowerzysta przejechał drogę 120 km w czasie 4 h. Oblicz prędkość.", "30 km/h");
    }

    @Test
    void usesPythagoreanTheorem() {
        assertAnswer("Oblicz przeciwprostokątną trójkąta prostokątnego o przyprostokątnych 6 i 8.", "10");
    }

    @Test
    void calculatesCircleAreaAndCircumference() {
        assertAnswer("Oblicz pole koła o promieniu 5 cm. Podaj wynik z pi.", "25π");
        assertAnswer("Oblicz długość okręgu o średnicy 12 cm. Podaj wynik z pi.", "12π");
    }

    @Test
    void calculatesSolidVolumes() {
        assertAnswer("Oblicz objętość prostopadłościanu o wymiarach 3 cm, 4 cm i 5 cm.", "60");
        assertAnswer("Graniastosłup ma pole podstawy 28 cm2 i wysokość 10 cm. Oblicz objętość.", "280");
        assertAnswer("Ostrosłup ma pole podstawy 45 cm2 i wysokość 8 cm. Oblicz objętość.", "120");
    }

    @Test
    void reflectsPointAcrossAxes() {
        assertAnswer("Odbij punkt (5,-2) względem osi OY.", "(-5,-2)");
        assertAnswer("Odbij punkt (-3,7) względem osi OX.", "(-3,-7)");
    }

    @Test
    void calculatesStatistics() {
        assertAnswer("Oblicz medianę liczb 2, 5, 7, 9, 12.", "7");
        assertAnswer("Oblicz rozstęp liczb 4, 9, 11, 18.", "14");
        assertAnswer("Znajdź dominantę liczb 2, 3, 3, 5, 7.", "3");
    }

    @Test
    void continuesArithmeticSequence() {
        assertAnswer("Uzupełnij ciąg: 5, 9, 13, 17, ?", "21");
    }

    @Test
    void rejectsInvalidRomanNotation() {
        assertThat(solver.solve("IIII ile to w liczbie rzymskiej?")).isNull();
    }

    private void assertAnswer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
        assertThat(result.steps()).as(question).hasSizeGreaterThanOrEqualTo(3);
    }
}
