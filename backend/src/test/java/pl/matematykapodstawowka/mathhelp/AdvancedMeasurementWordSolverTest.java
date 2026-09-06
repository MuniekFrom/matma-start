package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdvancedMeasurementWordSolverTest {
    private final AdvancedMeasurementWordSolver solver = new AdvancedMeasurementWordSolver();

    @Test void convertsCompoundMeasurements() {
        answer("Zapisz 2 m 35 cm w metrach", "2,35 m");
        answer("Ile to 1 kg 700 g w kilogramach?", "1,7 kg");
        answer("Zapisz 3 l 250 ml w litrach", "3,25 l");
    }

    @Test void calculatesMoneyChange() {
        answer("Zakup kosztuje 34,70 zł. Zapłacono 50 zł. Ile wynosi reszta?", "15,30 zł");
        answer("Zapłacono 100 zł, a produkt kosztuje 63,25 zł. Ile reszty?", "36,75 zł");
    }

    @Test void handlesTemperatureChangesAcrossZero() {
        answer("Temperatura wynosiła -3°C i wzrosła o 8°C. Ile wynosi teraz?", "5°C");
        answer("Temperatura wynosiła 4°C i spadła o 9°C. Ile wynosi teraz?", "-5°C");
    }

    @Test void solvesMotionWithMinutesAndAverageSpeed() {
        answer("Samochód jedzie z prędkością 60 km/h przez 30 minut. Jaką drogę pokona?", "30 km");
        answer("Łącznie przejechano 180 km w 3 godziny. Oblicz prędkość średnią.", "60 km/h");
    }

    @Test void addsDurationToClockTime() {
        answer("Film zaczął się o godzinie 14:35 i trwał 50 minut. O której się zakończył?", "15:25");
    }

    @Test void calculatesDrawingLengthFromRealLength() {
        answer("W skali 1:100 rzeczywista długość 5 m. Ile to na rysunku?", "5 cm");
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
