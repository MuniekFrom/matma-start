package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdvancedGeometryReasoningSolverTest {
    private final AdvancedGeometryReasoningSolver solver = new AdvancedGeometryReasoningSolver();

    @Test void calculatesAnglesFromTextualRelations() {
        answer("Kąt przyległy do kąta 128° ma ile stopni?", "52°");
        answer("Kąt wierzchołkowy do kąta 74° ma ile stopni?", "74°");
        answer("W równoległoboku kąt ma 72°. Ile ma kąt sąsiedni?", "108°");
        answer("Trójkąt równoramienny ma kąt przy wierzchołku 40°. Oblicz kąty przy podstawie.", "70°");
    }

    @Test void verifiesTriangleInequality() {
        answer("Czy boki 4, 6 i 9 mogą tworzyć trójkąt?", "Tak");
        answer("Czy boki 2, 3 i 6 mogą tworzyć trójkąt?", "Nie");
    }

    @Test void calculatesMissingLegUsingPythagoreanTheorem() {
        answer("Przeciwprostokątna ma 13 cm, a jedna przyprostokątna 5 cm. Oblicz drugą przyprostokątną.", "12");
    }

    @Test void handlesSpecialRightTriangles() {
        answer("W trójkącie 45°-45°-90° przyprostokątna ma 7 cm. Oblicz przeciwprostokątną.", "7√2");
        answer("W trójkącie 30°-60°-90° przeciwprostokątna ma 10 cm. Oblicz krótszą przyprostokątną.", "5");
        answer("W trójkącie 30°-60°-90° krótsza przyprostokątna ma 4 cm. Oblicz dłuższą przyprostokątną.", "4√3");
    }

    @Test void refusesGeometryThatNeedsAMissingDrawing() {
        assertThat(solver.solve("Na rysunku są dwie proste. Oblicz zaznaczony kąt.")).isNull();
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
