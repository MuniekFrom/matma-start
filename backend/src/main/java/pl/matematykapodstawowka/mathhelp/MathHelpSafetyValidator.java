package pl.matematykapodstawowka.mathhelp;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MathHelpSafetyValidator {
    private static final Pattern OPTION = Pattern.compile("(?:^|\\s)([a-d])\\)\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern ANSWER_OPTION = Pattern.compile("^\\s*([a-d])\\)\\s*(.+)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBER = Pattern.compile("-?\\d+(?:[.,]\\d+)?");
    private static final Pattern EXPLICIT_OPERATION = Pattern.compile("[+\\-*/:×÷·]");
    private static final Pattern VARIABLE = Pattern.compile("(?<![\\p{L}])(?:x|y)(?![\\p{L}])", Pattern.CASE_INSENSITIVE);

    public MathHelpSolution verify(String question, MathHelpSolution candidate) {
        MathHelpSolution scopeRejection = MathHelpScopeGuard.rejectIfOutOfScope(question);
        if (scopeRejection != null) return scopeRejection;
        if (!candidate.supported()) return candidate;
        if (candidate.answer() == null || candidate.answer().isBlank()) return rejected();
        if (candidate.steps() == null || candidate.steps().size() < 2) return rejected();
        if (candidate.steps().stream().anyMatch(step -> step == null || step.isBlank())) return rejected();
        if (candidate.steps().stream().anyMatch(CalculationCheck::hasIncorrectEquality)) {
            return rejected("Kontrola działań wykryła niezgodność w obliczeniach.");
        }

        String normalizedQuestion = normalize(question);
        String normalizedAnswer = normalize(candidate.answer());
        if (containsInvalidValue(normalizedAnswer)) return rejected();

        int optionCount = countOptions(question);
        boolean asksForChoice = optionCount >= 2 || normalizedQuestion.contains("wybierz")
                || normalizedQuestion.contains("właściwąodpowiedź");
        if (asksForChoice && optionCount >= 2 && !matchesPresentedOption(question, candidate.answer())) {
            return rejected("Rozpoznałem sposób rozwiązania, ale nie potrafię jednoznacznie dopasować wyniku do podanych odpowiedzi A–D.");
        }

        int numberCount = countNumbers(question);
        boolean explicitSingleAction = "Wyrażenie z kolejnością działań".equals(candidate.title())
                || "Działanie zapisane słowami".equals(candidate.title());
        if ("DZIAŁANIA".equals(candidate.topic())
                && numberCount > 2
                && !explicitSingleAction) {
            return rejected("W zadaniu występuje kilka liczb i zależności. Proste działanie nie wystarcza do bezpiecznego wyznaczenia odpowiedzi.");
        }

        boolean hasVariables = VARIABLE.matcher(question).find();
        if (hasVariables && "DZIAŁANIA".equals(candidate.topic()) && !EXPLICIT_OPERATION.matcher(question).find()) {
            return rejected("Zadanie zawiera zmienne, dlatego nie będę traktować go jak zwykłego działania na pierwszych liczbach.");
        }
        return candidate;
    }

    private static boolean matchesPresentedOption(String question, String answer) {
        Matcher answerMatcher = ANSWER_OPTION.matcher(answer);
        if (!answerMatcher.matches()) return false;
        Matcher options = OPTION.matcher(question);
        java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        java.util.ArrayList<Integer> starts = new java.util.ArrayList<>(), ends = new java.util.ArrayList<>();
        while (options.find()) { labels.add(options.group(1)); starts.add(options.start()); ends.add(options.end()); }
        for (int i = 0; i < labels.size(); i++) {
            if (!labels.get(i).equalsIgnoreCase(answerMatcher.group(1))) continue;
            String option = question.substring(ends.get(i), i + 1 < labels.size() ? starts.get(i + 1) : question.length()).trim();
            return AnswerComparison.compare(option, answerMatcher.group(2)) == AnswerComparison.Match.EQUAL;
        }
        return false;
    }

    private static int countOptions(String question) {
        Matcher matcher = OPTION.matcher(question.toLowerCase(Locale.ROOT));
        int count = 0;
        while (matcher.find()) count++;
        return count;
    }

    private static int countNumbers(String question) {
        Matcher matcher = NUMBER.matcher(question);
        int count = 0;
        while (matcher.find()) count++;
        return count;
    }

    private static boolean containsInvalidValue(String answer) {
        return answer.contains("nan") || answer.contains("infinity") || answer.contains("nieskończoność");
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replace(',', '.')
                .replace('×', '*')
                .replace('·', '*')
                .replace('÷', '/')
                .replace('−', '-')
                .replaceAll("\\s+", "");
    }

    private static MathHelpSolution rejected() {
        return rejected("Nie udało się potwierdzić wyniku dodatkowymi regułami kontrolnymi.");
    }

    private static MathHelpSolution rejected(String reason) {
        return new MathHelpSolution(
                "OUT_OF_SCOPE",
                "Nie podam niezweryfikowanej odpowiedzi",
                List.of(
                        reason,
                        "Dla bezpieczeństwa nie zgaduję wyniku, jeśli analiza treści nie jest jednoznaczna.",
                        "Możesz spróbować wpisać krótszą treść albo samo działanie wynikające z zadania."
                ),
                "Nie podaję wyniku, ponieważ mógłby wprowadzić Cię w błąd.",
                "Przykład: Oblicz (24 + 16) ÷ 5.",
                false
        );
    }
}

