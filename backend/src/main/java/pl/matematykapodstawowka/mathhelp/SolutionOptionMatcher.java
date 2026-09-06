package pl.matematykapodstawowka.mathhelp;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dopasowuje obliczony wynik do odpowiedzi A-D bez zgadywania etykiety. */
final class SolutionOptionMatcher {
    private static final Pattern OPTION = Pattern.compile("(?:^|\\s)([a-d])\\)\\s*", Pattern.CASE_INSENSITIVE);

    private SolutionOptionMatcher() {}

    static String attach(String question, String answer) {
        Matcher matcher = OPTION.matcher(question);
        List<Position> options = new ArrayList<>();
        while (matcher.find()) options.add(new Position(matcher.group(1).toUpperCase(Locale.ROOT), matcher.start(), matcher.end()));
        if (options.size() < 2) return answer;

        String selected = null;
        for (int index = 0; index < options.size(); index++) {
            Position current = options.get(index);
            int end = index + 1 < options.size() ? options.get(index + 1).start : question.length();
            String optionText = question.substring(current.valueStart, end).trim();
            if (AnswerComparison.compare(answer, optionText) != AnswerComparison.Match.DIFFERENT) {
                if (selected != null) return answer;
                selected = current.label + ") " + answer;
            }
        }
        return selected == null ? answer : selected;
    }

    private record Position(String label, int start, int valueStart) {}
}
