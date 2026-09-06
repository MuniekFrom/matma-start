package pl.matematykapodstawowka.mathhelp;

import java.util.regex.Pattern;

/** Independent recalculation of explicit numerical equalities; symbolic steps are left to their solver. */
final class CalculationCheck {
    private static final Pattern NUMERIC = Pattern.compile("[-+\\d.,()*/:×÷·\\s]+");
    private CalculationCheck() {}
    static boolean hasIncorrectEquality(String text) {
        for (String rawLine : text.replace('−', '-').split("[\\n;]")) {
            String line = rawLine.trim().replaceFirst("[.]$", "");
            // Only a colon followed by whitespace is a prose separator, not numerical division.
            String[] explanation = line.split(":\\s+", 2);
            if (explanation.length == 2 && explanation[0].matches(".*\\p{L}.*")) line = explanation[1];
            String[] parts = line.split("=", -1);
            for (int i = 1; i < parts.length; i++) {
                String left = parts[i - 1].trim(), right = parts[i].trim();
                if (!NUMERIC.matcher(left).matches() || !NUMERIC.matcher(right).matches()) continue;
                var a = ArithmeticExpressionEvaluator.evaluate(left);
                var b = ArithmeticExpressionEvaluator.evaluate(right);
                if (a.isEmpty() || b.isEmpty() || a.get().value().compareTo(b.get().value()) != 0) return true;
            }
        }
        return false;
    }
}
