package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class SemanticRegressionTest {
    private final MathProblemSolver solver = new MathProblemSolver();
    private final MathHelpSafetyValidator validator = new MathHelpSafetyValidator();
    private final SolutionAttemptEvaluator evaluator = new SolutionAttemptEvaluator();

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "12|112|INCORRECT", "12|1,2|INCORRECT", "1/2|2/4|CORRECT", "1/2|-1/2|INCORRECT",
        "1/2|2/0|INCORRECT", "1/2|0,5|CORRECT", "1/3|2/6|CORRECT", "1/3|0,333|INCORRECT",
        "1/2|1/2 + 1|INCORRECT", "24 cm²|24 cm|INCORRECT", "24 cm²|24|ALMOST",
        "100 cm|1 m|CORRECT", "1 m²|10000 cm²|CORRECT", "1 kg|1000 g|CORRECT",
        "14 koleżanek i 7 kolegów|14 kolegów i 7 koleżanek|INCORRECT",
        "14 koleżanek i 7 kolegów|7 kolegów i 14 koleżanek|CORRECT",
        "14 koleżanek i 7 kolegów|14 i 7|INCORRECT",
        "25|18 + 7 = 25|CORRECT", "25|18 + 6 = 25|INCORRECT", "25|25 + 1|INCORRECT",
        "B) 12|A) 12|INCORRECT", "B) 12|B|CORRECT", "B) 12|B) 112|INCORRECT",
        "x = 3|y = 3|INCORRECT",
        "3/4 > 5/8|3/4 < 5/8|INCORRECT",
        "Nie. Ma łącznie 7 zł, więc brakuje 1 zł.|Tak. Ma łącznie 7 zł, więc brakuje 1 zł.|INCORRECT"
    })
    void gradesMathematicalMeaning(String expected, String given, String status) {
        assertThat(evaluator.evaluate(expected, List.of("Wypisz dane.", "Oblicz."), given).status()).isEqualTo(status);
    }

    @Test void keepsCountsSeparateAndRespectsNegation() {
        answer("Ania miała 10 książek. Dostała 3 długopisy. Ile książek ma teraz?", "Jest 10 książek.");
        answer("Ania ma 10 książek. Dostała od mamy 3 długopisy. Ile książek ma teraz?", "Jest 10 książek.");
        answer("Ania miała 10 książek. Nie dostała 3 książek. Ile książek ma teraz?", "Jest 10 książek.");
        answer("Ania miała 10 książek. Nie dostała 3 książek, ale dostała 2 książki. Ile książek ma teraz?", "Jest 12 książek.");
        answer("W bibliotece było 125 książek. Wypożyczono 37, zwrócono 12 i zniszczono 5. Ile książek jest teraz?", "Jest 95 książek.");
        answer("W bibliotece było 125 książek. Wypożyczono 37, a następnie zwrócono 12. Ile książek wypożyczono?", "Łącznie wypożyczono 37 książek.");
    }

    @Test void asksForTheActualGroup() {
        String facts = "W klasie jest 24 uczniów, a 3/8 to dziewczynki. ";
        answer(facts + "Ilu jest chłopców?", "Jest 15 chłopców.");
        answer(facts + "Ile jest dziewcząt?", "Jest 9 dziewcząt.");
        answer(facts + "Ilu jest uczniów?", "Jest 24 uczniów.");
        rejected(facts + "Ilu jest nauczycieli?");
        rejected(facts + "Ilu chłopców nosi okulary?");
        rejected("W klasie jest 24 uczniów, a 3/0 to dziewczynki. Ilu jest chłopców?");
        rejected("W klasie jest 25 uczniów, a 3/8 to dziewczynki. Ilu jest chłopców?");
    }

    @Test void prioritizesTwoGroupsAndChecksAllConstraints() {
        answer("W klasie jest 26 uczniów. Dziewcząt jest o 4 więcej niż chłopców. Ile jest dziewcząt i chłopców?", "15 dziewcząt i 11 chłopców.");
        answer("W klasie jest 26 uczniów. Dziewcząt jest o 4 mniej niż chłopców. Ilu jest chłopców?", "15 chłopców.");
        answer("W klasie jest 26 uczniów. Dziewcząt jest o 4 więcej niż chłopców. Ilu jest uczniów?", "26 uczniów.");
        rejected("W klasie jest 10 uczniów. Dziewcząt jest o 14 więcej niż chłopców. Ile jest dziewcząt i chłopców?");
        rejected("W klasie jest 25 uczniów. Dziewcząt jest o 4 więcej niż chłopców. Ile jest dziewcząt i chłopców?");
        rejected("W klasie jest 26 uczniów. Dziewcząt jest o 4 więcej niż chłopców. Ilu chłopców nosi okulary?");
    }

    @Test void ignoresClearlyUnrelatedMeasurements() {
        String facts = "W pudełku jest 5 czerwonych, 3 niebieskie i 2 zielone klocki. ";
        answer(facts + "Ile klocków jest razem?", "Razem jest 10 klocków.");
        answer(facts + "Pudełko waży 100 gramów. Ile klocków jest razem?", "Razem jest 10 klocków.");
        answer(facts + "Pudełko ma 20 cm długości. Ile klocków jest razem?", "Razem jest 10 klocków.");
    }

    @Test void distinguishesUnitPriceFromGroupCostAndChange() {
        answer("Kupiono 3 zeszyty po 4 zł i 2 długopisy po 5 zł. Ile zapłacono razem?", "Łącznie trzeba zapłacić 22 zł.");
        answer("Kupiono 3 zeszyty za 4 zł i 2 długopisy za 5 zł. Ile zapłacono razem?", "Łącznie trzeba zapłacić 9 zł.");
        answer("Kupiono 3 zeszyty po 4 zł i 2 długopisy za 5 zł. Ile zapłacono razem?", "Łącznie trzeba zapłacić 17 zł.");
        answer("Kupiono 3 zeszyty po 4 zł i 2 długopisy po 5 zł. Zapłacono banknotem 50 zł. Ile reszty otrzymano?", "Reszta wynosi 28 zł.");
        rejected("Kupiono 3 zeszyty po 4 zł i 2 długopisy po 5 zł. Ile reszty otrzymano?");
    }

    @Test void includesAllPartsOfTravelTime() {
        answer("Rowerzysta przejechał 36 km w 2 godziny i 30 minut. Z jaką prędkością jechał?", "Średnia prędkość wynosi 14,4 km/h.");
        answer("Rowerzysta przejechał 36 km w 1 godzinę i 30 minut. Z jaką prędkością jechał?", "Średnia prędkość wynosi 24 km/h.");
        answer("Rowerzysta przejechał drogę 36 km w czasie 2 godz. i 30 min. Z jaką prędkością jechał?", "Średnia prędkość wynosi 14,4 km/h.");
    }

    @Test void numbersAndWordingVariationsPreserveTheRelationships() {
        for (int boys = 2; boys <= 12; boys++) {
            int girls = boys + 4;
            answer("W klasie jest " + (boys + girls) + " uczniów. Dziewcząt jest o 4 więcej niż chłopców. Ilu jest chłopców?", boys + " chłopców.");
            for (String unrelated : List.of("długopisy", "zeszyty", "piłki")) {
                answer("Ania miała " + boys + " książek. Dostała 3 " + unrelated + ". Ile książek ma teraz?", "Jest " + boys + " książek.");
            }
        }
    }

    @Test void rejectsUnaccountedChangesAndOtherActors() {
        rejected("W bibliotece było 125 książek. Wypożyczono 37 i zagubiono 5. Ile książek jest teraz?");
        rejected("Ania miała 10 książek. Bartek dostał 3 książki. Ile książek ma teraz?");
        rejected("Ania miała 10 książek. Dostała 3 nowe książki. Ile książek ma teraz?");
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = validator.verify(question, solver.solve(question));
        assertThat(result.supported()).as(question + " -> " + result.answer()).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
    }
    private void rejected(String question) {
        assertThat(validator.verify(question, solver.solve(question)).supported()).as(question).isFalse();
    }
}
