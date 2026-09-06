package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExtendedCurriculumFamiliesIntegrationTest {
    private final MathProblemSolver solver = new MathProblemSolver();

    @Test
    void routesNewNumberConceptTasks() {
        answer("Podaj liczbę przeciwną do -12", "12");
        answer("Zapisz 1/3 w postaci rozwinięcia dziesiętnego okresowego", "0,(3)");
        answer("Jakim procentem liczby 80 jest liczba 20?", "25%");
    }

    @Test
    void routesNewMeasurementAndMotionTasks() {
        answer("Za zakupy zapłacono 37,50 zł banknotem 50 zł. Ile reszty otrzymano?", "12,50 zł");
        answer("Samochód przejechał 90 km w 45 minut. Oblicz prędkość w km/h.", "120 km/h");
        answer("Lekcja zaczęła się o 08:35 i trwała 45 minut. O której się skończyła?", "09:20");
    }

    @Test
    void routesNewGeometryStatisticsAndProbabilityTasks() {
        answer("Jaki to trójkąt o bokach 5, 5 i 8?", "trójkąt równoramienny");
        answer("Oblicz sumę kątów wewnętrznych ośmiokąta", "1080°");
        answer("Jakie jest prawdopodobieństwo otrzymania sumy 7 w dwóch rzutach kostką?", "1/6");
        answer("Spośród 20 uczniów 8 wybrało autobus. Jaki procent uczniów go wybrał?", "40%");
    }


    @Test
    void routesPolynomialTransformations() {
        answer("Uprość 3(2x - 5) - 2(x + 1)", "4x - 17");
        answer("Pomnóż (x + 3)(x - 2)", "x² + x - 6");
    }
    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
