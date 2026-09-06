package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdvancedGeometryStatisticsSolverTest {
    private final AdvancedGeometryStatisticsSolver solver = new AdvancedGeometryStatisticsSolver();

    @Test void classifiesAnglesAndTriangles() {
        answer("Określ rodzaj kąta 125°", "kąt rozwarty");
        answer("Jaki to trójkąt o bokach 5, 5 i 8?", "trójkąt równoramienny");
        answer("Określ rodzaj trójkąta o kątach 30°, 60° i 90°", "trójkąt prostokątny");
    }

    @Test void calculatesMissingSides() {
        answer("Prostokąt ma pole 48 cm2, a jeden bok 6 cm. Oblicz drugi bok.", "8");
        answer("Prostokąt ma obwód 30 cm, a jeden bok 8 cm. Oblicz drugi bok.", "7");
        answer("Kwadrat ma pole 81 cm2. Oblicz długość boku.", "9");
    }

    @Test void handlesPolygonAngles() {
        answer("Oblicz sumę kątów wewnętrznych ośmiokąta", "1080°");
        answer("Oblicz jeden kąt wewnętrzny sześciokąta foremnego", "120°");
    }

    @Test void countsSolidElements() {
        answer("Ile krawędzi ma graniastosłup pięciokątny?", "15");
        answer("Ile wierzchołków ma graniastosłup sześciokątny?", "12");
        answer("Ile ścian ma prostopadłościan?", "6");
    }

    @Test void calculatesMultiStageProbability() {
        answer("Jakie jest prawdopodobieństwo otrzymania sumy 7 w dwóch rzutach kostką?", "1/6");
        answer("W urnie są 3 czerwone kule i 2 niebieskie kule. Oblicz prawdopodobieństwo wylosowania dwóch czerwonych bez zwracania.", "3/10");
    }

    @Test void calculatesFrequencyAsPercent() {
        answer("Spośród 20 uczniów 8 wybrało autobus. Jaki procent uczniów go wybrał?", "40%");
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
