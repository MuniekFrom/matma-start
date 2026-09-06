package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdvancedAppliedRuleSolverTest {
    private final AdvancedAppliedRuleSolver solver = new AdvancedAppliedRuleSolver();

    @Test void calculatesAreasAndPerimeters() {
        answer("Oblicz pole trójkąta o podstawie 8 cm i wysokości 5 cm", "20");
        answer("Równoległobok ma podstawę 9 cm i wysokość 4 cm. Oblicz pole", "36");
        answer("Trapez ma podstawy 8 cm i 12 cm oraz wysokość 5 cm. Oblicz pole", "50");
        answer("Oblicz obwód trójkąta o bokach 5 cm, 7 cm i 8 cm", "20");
    }

    @Test void calculatesMissingAngles() {
        answer("W trójkącie kąty mają 45° i 65°. Oblicz trzeci kąt", "70°");
        answer("W czworokącie trzy kąty mają 80°, 90° i 110°. Oblicz brakujący kąt", "80°");
    }

    @Test void calculatesSurfaceAreas() {
        answer("Oblicz pole powierzchni sześcianu o krawędzi 3 cm", "54");
        answer("Oblicz pole powierzchni prostopadłościanu o wymiarach 2 cm, 3 cm i 4 cm", "52");
    }

    @Test void handlesSpecialTriangleFormulas() {
        answer("Oblicz przekątną kwadratu o boku 6 cm", "6√2");
        answer("Oblicz wysokość trójkąta równobocznego o boku 8 cm", "4√3");
    }

    @Test void solvesEquationsWithUnknownOnBothSides() {
        answer("Rozwiąż równanie 5x + 3 = 2x + 18", "x = 5");
    }

    @Test void solvesProportions() {
        answer("Rozwiąż proporcję 3/5 = x/20", "x = 12");
        answer("Wyznacz x w proporcji 3/5 = 12/x", "x = 20");
    }

    @Test void calculatesRealDistanceFromScale() {
        answer("Na mapie w skali 1:50000 odległość wynosi 4 cm. Ile to w terenie rzeczywistym?", "2 km");
    }

    @Test void handlesVatAndCompoundDeposit() {
        answer("Cena netto wynosi 200 zł, VAT to 23%. Oblicz cenę brutto", "246 zł");
        answer("Wpłacono na lokatę 1000 zł, oprocentowanie 5% na 2 lata z kapitalizacją. Ile będzie?", "1102,5 zł");
    }

    @Test void calculatesElementaryProbability() {
        answer("Jakie jest prawdopodobieństwo wyrzucenia liczby parzystej w rzucie kostką?", "1/2");
        answer("Jakie jest prawdopodobieństwo wyrzucenia dwóch orłów w dwóch rzutach monetą?", "1/4");
        answer("W urnie są 3 czerwone kule i 5 niebieskich kul. Oblicz prawdopodobieństwo wylosowania czerwonej kuli", "3/8");
    }

    @Test void appliesMultiplicationCountingRule() {
        answer("Ania ma 4 koszulki i 3 pary spodni. Ile strojów może utworzyć?", "12");
    }

    @Test void ignoresUnclearGeometry() {
        assertThat(solver.solve("Narysuj dowolny trójkąt i opisz go")).isNull();
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
