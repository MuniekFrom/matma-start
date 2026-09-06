package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExtendedCurriculumProblemSolverTest {
    private final ExtendedCurriculumProblemSolver solver = new ExtendedCurriculumProblemSolver();

    @Test void handlesRemaindersAndMixedNumbers() {
        answer("Dane są liczby: 91, 92, 95, 97. Która z podanych liczb przy dzieleniu przez 7 daje resztę 1?", "92");
        answer("Oblicz 2 1/3 + 1 5/6 i podaj wynik jako liczbę mieszaną.", "4 1/6");
        answer("Oblicz 3 1/2 : 1 3/4.", "2");
    }

    @Test void solvesLinearInequalities() {
        answer("Rozwiąż nierówność 4x - 7 < 13", "x < 5");
        answer("Rozwiąż nierówność -2x + 3 >= 11", "x <= -4");
        answer("Rozwiąż nierówność 5x + 2 > 2x + 11", "x > 3");
    }

    @Test void solvesMultiStepAlgebraStories() {
        answer("Suma trzech kolejnych liczb całkowitych wynosi 42. Znajdź te liczby.", "13, 14, 15");
        answer("Stosunek dziewcząt do chłopców wynosi 3:5. Razem jest 32 uczniów. Ile jest dziewcząt?", "12");
        answer("Sprzedano 30 biletów normalnych i ulgowych. Bilet normalny kosztuje 20 zł, a bilet ulgowy 12 zł. Utarg wyniósł 456 zł. Ile sprzedano biletów normalnych?", "12");
        answer("Przeczytano 1/3 książki, a potem 1/4 pozostałej części. Jaka część książki została?", "1/2");
    }

    @Test void handlesSequencesAndCoordinates() {
        answer("Pierwszy wyraz ciągu arytmetycznego wynosi 5, a różnica ciągu wynosi 3. Oblicz 20. wyraz.", "62");
        answer("Pierwszy wyraz ciągu arytmetycznego wynosi 4, a różnica ciągu wynosi 3. Oblicz sumę pierwszych 12 wyrazów.", "246");
        answer("Wyznacz środek odcinka o końcach A(1, 3) i B(7, 9).", "(4, 6)");
    }

    @Test void handlesSimilarityAndSolidGeometry() {
        answer("W dwóch podobnych trójkątach bok 6 cm odpowiada bokowi 9 cm. Inny bok pierwszego trójkąta ma 8 cm. Oblicz odpowiadający bok drugiego.", "12");
        answer("Oblicz przekątną prostopadłościanu o krawędziach 3 cm, 4 cm i 12 cm.", "13");
    }

    @Test void handlesRatesAndWeightedAverage() {
        answer("6 robotników wykonuje tę samą pracę w 15 dni. Ile dni potrzebuje 10 robotników w tym samym tempie?", "9 dni");
        answer("Samochód przejechał 60 km w 1 h, a następnie przejechał 90 km w 2 h. Oblicz średnią prędkość.", "50 km/h");
        answer("Uczeń otrzymał 3 oceny równe 4 i 2 oceny równe 5. Oblicz średnią.", "4,4");
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
        assertThat(result.steps()).as(question).hasSizeGreaterThanOrEqualTo(3);
    }
}
