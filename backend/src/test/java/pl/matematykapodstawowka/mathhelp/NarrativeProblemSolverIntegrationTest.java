package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NarrativeProblemSolverIntegrationTest {
    private final MathProblemSolver solver = new MathProblemSolver();
    private final MathHelpSafetyValidator validator = new MathHelpSafetyValidator();

    @Test void routesMultiStepElementaryStories() {
        answer("Mama kupiła 4 paczki po 6 jogurtów i 3 pojedyncze jogurty. Ile kupiła razem?", "27");
        answer("Kasia miała 80 zł. Wydała 24 zł na książkę i 17 zł na zeszyty. Ile jej zostało?", "39");
        answer("Ola ma 24 naklejki, a Jan 17. O ile więcej ma Ola?", "7");
    }

    @Test void routesRelationalStories() {
        answer("Ania i Bartek mają razem 26 lat. Ania jest o 4 lata starsza od Bartka. Ile lat ma Bartek?", "11 lat");
        answer("Suma pewnej liczby i jej trzykrotności wynosi 52. Oblicz tę liczbę.", "13");
        answer("Jeden bok prostokąta jest o 3 cm dłuższy od drugiego, a obwód wynosi 30 cm. Oblicz długości boków.", "6 cm i 9 cm");
        answer("Na trzynaste urodziny Asi przyszło 21 osób. Wśród gości było 2 razy więcej koleżanek niż kolegów. Ile było koleżanek, a ilu kolegów?", "14 koleżanek i 7 kolegów");
    }

    @Test void routesPracticalMoneyTimeAndRatioStories() {
        answer("Płacisz 20 zł za zakupy kosztujące 13 zł 40 gr. Ile reszty otrzymasz?", "6 zł 60 gr");
        answer("Zajęcia trwały od 08:35 do 10:05. Ile czasu trwały?", "1 godz. 30 min");
        answer("Podziel 560 zł w stosunku 3:5. Podaj mniejszą część.", "210 zł");
    }

    @Test void routesPercentageAverageAndFractionStories() {
        answer("Po podwyżce o 20% cena wynosi 600 zł. Jaka była wcześniej?", "500 zł");
        answer("Średnia 4 liczb wynosi 12. Trzy z nich to 8, 11 i 15. Oblicz czwartą.", "14");
        answer("Przeczytano 2/5 książki, a potem 1/5. Jaka część została?", "2/5");
        answer("Ania przeczytała książkę, która miała 116 stron, w ciągu trzech dni. Pierwszego dnia przeczytała 36 stron, drugiego - 48 stron. Jaką część całej książki przeczytała trzeciego dnia?", "8/29");
    }


    @Test
    void attachesCalculatedMultipleChoiceAnswer() {
        String question = "Podziel 560 zł w stosunku 3:5. Podaj mniejszą część. A) 180 zł B) 210 zł C) 280 zł D) 350 zł";
        MathHelpSolution result = validator.verify(question, solver.solve(question));

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("B) 210 zł");
    }
    private void answer(String question, String expected) {
        MathHelpSolution result = validator.verify(question, solver.solve(question));
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
