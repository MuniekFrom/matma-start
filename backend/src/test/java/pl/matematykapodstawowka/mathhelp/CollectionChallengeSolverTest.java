package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CollectionChallengeSolverTest {
    private final MathProblemSolver solver = new MathProblemSolver();
    private final MathHelpSafetyValidator validator = new MathHelpSafetyValidator();

    @Test void solvesMultiStageMotionProblems() {
        answer("Dwa samochody wyruszyły naprzeciw siebie z miast odległych o 420 km. Jechały z prędkościami 60 km/h i 80 km/h. Po ilu godzinach się spotkają?", "3 h");
        answer("Trasa ma 300 km. Pociąg jechał przez 2 h z prędkością 90 km/h. Ile zostało kilometrów do przejechania?", "120 km");
    }

    @Test void solvesCompositeAreaAndPieChartProblems() {
        answer("Z prostokąta o wymiarach 10 cm i 8 cm wycięto kwadrat o boku 3 cm. Oblicz pole pozostałej figury.", "71 cm²");
        answer("Jaki kąt środkowy na diagramie kołowym odpowiada 25% wszystkich odpowiedzi?", "90°");
    }

    @Test void derivesMissingSolidDimensions() {
        answer("Objętość graniastosłupa wynosi 480 cm³, a wysokość wynosi 12 cm. Oblicz pole podstawy.", "40");
        answer("Objętość ostrosłupa wynosi 140 cm³, a pole podstawy wynosi 35 cm². Oblicz wysokość.", "12");
    }

    @Test void solvesCoordinateSymmetryAndCirclePosition() {
        answer("Punkt A=(4, 6) odbito symetrycznie względem punktu S=(1, 2). Podaj współrzędne obrazu.", "(-2, -2)");
        answer("Dwa okręgi mają promienie 4 cm i 5 cm, a odległość ich środków wynosi 6 cm. Ile mają punktów wspólnych?", "2");
        answer("Dwa okręgi mają promienie 4 cm i 7 cm, a odległość ich środków wynosi 11 cm. Ile mają punktów wspólnych?", "1");
    }

    @Test void countsArrangementsWithoutRepetition() {
        answer("Ile trzycyfrowych kodów bez powtórzeń można utworzyć z cyfr: 1, 2, 3, 4, 5?", "60");
        answer("Ile trzycyfrowych liczb bez powtórzeń można utworzyć z cyfr: 0, 1, 2, 3?", "18");
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = validator.verify(question, solver.solve(question));
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
        assertThat(result.steps()).as(question).hasSizeGreaterThanOrEqualTo(3);
    }
}
