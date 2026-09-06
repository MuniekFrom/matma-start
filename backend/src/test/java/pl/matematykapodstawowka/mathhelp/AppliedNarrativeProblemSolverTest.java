package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AppliedNarrativeProblemSolverTest {
    private final AppliedNarrativeProblemSolver solver = new AppliedNarrativeProblemSolver();

    @Test void handlesZlotyAndGrosz() {
        answer("Płacisz 20 zł za zakupy kosztujące 13 zł 40 gr. Ile reszty otrzymasz?", "6 zł 60 gr");
        answer("Oblicz razem: 2 zł 80 gr + 3 zł 50 gr", "6 zł 30 gr");
    }

    @Test void calculatesElapsedTime() {
        answer("Zajęcia trwały od 08:35 do 10:05. Ile czasu trwały?", "1 godz. 30 min");
        answer("Pociąg jechał od 23:30 do 01:10. Jak długo jechał?", "1 godz. 40 min");
    }

    @Test void dividesProportionally() {
        answer("Podziel 560 zł w stosunku 3:5. Podaj mniejszą część.", "210 zł");
        answer("Podziel 420 w stosunku 2:3:5. Podaj wszystkie części.", "84 i 126 i 210");
    }

    @Test void handlesInitialAndSequentialPercentageChanges() {
        answer("Po podwyżce o 20% cena wynosi 600 zł. Jaka była wcześniej?", "500 zł");
        answer("Cena 200 zł została obniżona o 10%, a potem podwyższona o 20%. Ile wynosi teraz?", "216 zł");
        answer("Wartość wzrosła z 120 do 150. O ile procent?", "25%");
        answer("Cena spadła z 250 zł do 225 zł. O ile procent?", "10%");
    }

    @Test void derivesSumOrMissingValueFromAverage() {
        answer("Średnia pięciu liczb wynosi 14. Jaka jest ich suma?", "70");
        answer("Średnia 4 liczb wynosi 12. Trzy z nich to 8, 11 i 15. Oblicz czwartą.", "14");
    }

    @Test void calculatesWhatRemainsAfterUsingFractions() {
        answer("Przeczytano 2/5 książki, a potem 1/5. Jaka część została?", "2/5");
        answer("W zbiorniku było 120 l wody. Zużyto 1/4. Ile zostało?", "90 l");
    }

    @Test void calculatesMissingQuantityAndExpressesItAsAFractionOfTheWhole() {
        answer("Ania przeczytała książkę, która miała 116 stron, w ciągu trzech dni. Pierwszego dnia przeczytała 36 stron, drugiego - 48 stron. Jaką część całej książki przeczytała trzeciego dnia?", "8/29");
        answer("Trasa miała 75 km. Pierwszego dnia pokonano 20 km, a drugiego 25 km. Jaką część całej trasy pokonano trzeciego dnia?", "2/5");
        answer("Zbiór liczył 80 elementów. Najpierw sprawdzono 20 elementów, następnie 12 elementów. Jaką część całego zbioru sprawdzono w trzecim etapie?", "3/5");
        answer("Książka ma 90 stron. Na początku przeczytano 30 stron, a później 24 strony. Jaki ułamek książki przeczytano na końcu?", "2/5");
    }
    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
}
