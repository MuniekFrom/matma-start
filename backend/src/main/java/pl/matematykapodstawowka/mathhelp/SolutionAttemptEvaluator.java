package pl.matematykapodstawowka.mathhelp;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SolutionAttemptEvaluator {
    private static final Pattern OPTION = Pattern.compile("(?iu)^\\s*([a-d])\\s*[).:]\\s*");

    public MathHelpAttemptResponse evaluate(String expectedAnswer, List<String> expectedSteps, String rawAttempt) {
        String attempt = rawAttempt == null ? "" : rawAttempt.trim();
        if (attempt.isBlank()) return incorrect(expectedSteps, "Wpisz wynik albo swoje działania.");
        if (CalculationCheck.hasIncorrectEquality(attempt)) return incorrect(expectedSteps,
                "Co najmniej jedna z zapisanych równości liczbowych jest nieprawdziwa. Sprawdź swoje działania.");

        Matcher expectedOption = OPTION.matcher(expectedAnswer);
        Matcher givenOption = OPTION.matcher(attempt);
        boolean expectsOption = expectedOption.find();
        boolean givesOption = givenOption.find();
        if (expectsOption && attempt.matches("(?i)[a-d][).:]?")) {
            return expectedOption.group(1).equalsIgnoreCase(attempt.substring(0, 1))
                    ? correct() : incorrect(expectedSteps, "Wybrana odpowiedź nie zgadza się z rozwiązaniem.");
        }
        if (givesOption && (!expectsOption || !givenOption.group(1).equalsIgnoreCase(expectedOption.group(1)))) {
            return incorrect(expectedSteps, "Wybrana odpowiedź nie zgadza się z rozwiązaniem.");
        }
        String expected = expectsOption ? expectedAnswer.substring(expectedOption.end()) : expectedAnswer;
        String given = givesOption ? attempt.substring(givenOption.end()).replaceFirst("(?iu)^ponieważ wychodzi\\s+", "") : attempt;
        AnswerComparison.Match match = AnswerComparison.compare(expected, given);
        if (match == AnswerComparison.Match.EQUAL) return correct();
        if (match == AnswerComparison.Match.INCOMPLETE) {
            return new MathHelpAttemptResponse("ALMOST", "Uzupełnij odpowiedź",
                    "Wartość się zgadza. Dopisz jednostkę albo nazwę wielkości, której dotyczy wynik.",
                    "Sprawdź, o co pyta zadanie, i opisz otrzymany wynik.");
        }
        return incorrect(expectedSteps, "Odpowiedź nie zgadza się z rozwiązaniem. Sprawdź liczby, znaki, jednostki i nazwy grup.");
    }

    private MathHelpAttemptResponse correct() {
        return new MathHelpAttemptResponse("CORRECT", "Brawo — wynik jest poprawny",
                "Twoja odpowiedź zgadza się z wynikiem. Porównaj swoje rozumowanie z kolejnymi krokami.",
                "Możesz odsłonić rozwiązanie albo przejść do podobnego zadania.");
    }

    private MathHelpAttemptResponse incorrect(List<String> steps, String message) {
        return new MathHelpAttemptResponse("INCORRECT", "Sprawdź odpowiedź", message,
                steps == null || steps.isEmpty() ? "Wypisz dane i zaznacz, czego szukasz." : "Zacznij od tego: " + steps.getFirst());
    }
}
