package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dokładny parser liniowych wyrażeń z x, nawiasami, ułamkami i mnożeniem domyślnym. */
final class LinearAlgebraRuleSolver {
    private static final Pattern STANDALONE_VARIABLE = Pattern.compile("(?<!\\p{L})([a-zA-Z])(?!\\p{L})");
    private static final String SIDE = "[0-9xX()\\s.,+*/:·×÷-]+";
    private static final Pattern SIMPLIFY = Pattern.compile("(?:uprość|uproszcz|zredukuj|doprowadź)[^0-9xX(+-]*((?=[^.!?]*[xX])" + SIDE + ")");
    private static final Pattern INCOMPLETE_EQUATION = Pattern.compile(
            "równani\\p{L}*\\s*:?\\s*((?=[^.!?]*[xX])" + SIDE + ")");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution equation = equation(raw, text);
        if (equation != null) return equation;
        MathHelpSolution incompleteEquation = incompleteEquation(raw, text);
        if (incompleteEquation != null) return incompleteEquation;
        return simplify(raw, text);
    }

    private MathHelpSolution equation(String raw, String text) {
        if (!text.contains("=")) return null;
        Optional<EquationParts> extracted = extractEquation(text);
        if (extracted.isEmpty()) return null;
        String leftText = extracted.get().left();
        String rightText = extracted.get().right();
        char variable = extracted.get().variable();
        if (isLegacySimpleEquation(leftText, rightText, variable)) return null;
        Optional<LinearForm> leftResult = Parser.parse(leftText, variable);
        Optional<LinearForm> rightResult = Parser.parse(rightText, variable);
        if (leftResult.isEmpty() || rightResult.isEmpty()) return null;
        LinearForm left = leftResult.get(), right = rightResult.get();
        Fraction coefficient = left.coefficient.subtract(right.coefficient);
        Fraction constant = right.constant.subtract(left.constant);
        if (coefficient.isZero()) return null;
        Fraction result = constant.divide(coefficient);
        if (!left.at(result).equals(right.at(result))) return null;
        String symbol = String.valueOf(variable);
        return solution(raw, "RÓWNANIA", "Równanie liniowe z nawiasami lub ułamkami", List.of(
                "Upraszczam obie strony: " + format(left, variable) + " = " + format(right, variable) + ".",
                "Przenoszę wyrazy z " + symbol + " na lewą stronę, a liczby na prawą: "
                        + coefficient + symbol + " = " + constant + ".",
                "Dzielę obie strony przez " + coefficient + ": " + symbol + " = " + result + ".",
                "Sprawdzenie po podstawieniu: lewa i prawa strona mają wartość " + left.at(result) + "."
        ), symbol + " = " + result,
                "Rozwiąż równanie 4(" + symbol + " - 2) = 2" + symbol + " + 10.");
    }

    private MathHelpSolution incompleteEquation(String raw, String text) {
        if (text.contains("=") || !text.contains("równan") || !text.contains("x")) return null;
        Matcher matcher = INCOMPLETE_EQUATION.matcher(text);
        if (!matcher.find()) return null;

        String expression = trimTrailingWords(matcher.group(1));
        Optional<LinearForm> parsed = Parser.parse(expression, 'x');
        if (parsed.isEmpty()) return null;

        String simplified = format(parsed.get(), 'x');
        return new MathHelpSolution(
                "OUT_OF_SCOPE",
                "W równaniu brakuje znaku równości",
                List.of(
                        "Równanie musi mieć dwie strony połączone znakiem „=”. W podanej treści tego znaku nie ma.",
                        "Mogę jednak uprościć zapisane wyrażenie: " + expression + " = " + simplified + ".",
                        "Aby wyznaczyć jedną liczbę x, dopisz prawą stronę równania, na przykład „= 0” albo przepisz brakujący fragment zadania."
                ),
                "Podane wyrażenie upraszcza się do " + simplified + ", ale bez znaku „=” nie ma jednego rozwiązania.",
                "Rozwiąż równanie 3(x + 2) - 6 = x - 1.",
                false
        );
    }

    private MathHelpSolution simplify(String raw, String text) {
        if (!text.contains("x")) return null;
        Matcher matcher = SIMPLIFY.matcher(text);
        if (!matcher.find()) return null;
        String expression = trimTrailingWords(matcher.group(1));
        Optional<LinearForm> parsed = Parser.parse(expression, 'x');
        if (parsed.isEmpty()) return null;
        LinearForm result = parsed.get();
        return solution(raw, "WYRAŻENIA ALGEBRAICZNE", "Redukcja wyrazów podobnych", List.of(
                "Usuwam nawiasy i osobno grupuję wyrazy zawierające x oraz liczby.",
                "Suma współczynników przy x wynosi " + result.coefficient + ".",
                "Suma wyrazów stałych wynosi " + result.constant + ".",
                "Po redukcji otrzymuję " + format(result, 'x') + "."
        ), format(result, 'x'), "Uprość wyrażenie 4x + 3x - 5 + 2.");
    }

    private static String trimTrailingWords(String value) {
        return value.replaceAll("\\s+$", "").replaceAll("[+*/:-]\\s*$", "").trim();
    }

    private static Optional<EquationParts> extractEquation(String text) {
        int equals = text.indexOf('=');
        if (equals <= 0 || equals >= text.length() - 1) return Optional.empty();

        Character variable = findClosestVariable(text, equals);
        if (variable == null) return Optional.empty();

        int leftStart = equals - 1;
        while (leftStart >= 0 && isEquationCharacter(text, leftStart, variable)) leftStart--;

        int rightEnd = equals + 1;
        while (rightEnd < text.length() && isEquationCharacter(text, rightEnd, variable)) rightEnd++;

        String left = text.substring(leftStart + 1, equals).trim();
        String right = text.substring(equals + 1, rightEnd).trim();
        int instructionColon = left.indexOf(':');
        String symbol = String.valueOf(variable);
        if (instructionColon >= 0
                && left.substring(0, instructionColon).trim().equals(symbol)
                && left.substring(instructionColon + 1).contains(symbol)) {
            left = left.substring(instructionColon + 1).trim();
        }
        if (left.isEmpty() || right.isEmpty()) return Optional.empty();
        return Optional.of(new EquationParts(left, right, variable));
    }

    private static Character findClosestVariable(String text, int equals) {
        Matcher matcher = STANDALONE_VARIABLE.matcher(text);
        Character closest = null;
        int bestDistance = Integer.MAX_VALUE;
        while (matcher.find()) {
            int distance = Math.abs(matcher.start(1) - equals);
            if (distance <= 120 && distance < bestDistance) {
                closest = Character.toLowerCase(matcher.group(1).charAt(0));
                bestDistance = distance;
            }
        }
        return closest;
    }

    private static boolean isEquationCharacter(String text, int index, char variable) {
        char current = Character.toLowerCase(text.charAt(index));
        if (current == variable) {
            boolean joinedToLetterOnLeft = index > 0 && Character.isLetter(text.charAt(index - 1));
            boolean joinedToLetterOnRight = index + 1 < text.length() && Character.isLetter(text.charAt(index + 1));
            return !joinedToLetterOnLeft && !joinedToLetterOnRight;
        }
        return Character.isDigit(current)
                || Character.isWhitespace(current)
                || "().,+-*/:".indexOf(current) >= 0;
    }

    private static boolean isLegacySimpleEquation(String left, String right, char variable) {
        if (variable != 'x') return false;
        String number = "-?\\d+(?:[.,]\\d+)?";
        if (!right.matches(number)) return false;
        return left.matches("x\\s*[+-]\\s*" + number)
                || left.matches(number + "\\s*\\*?\\s*x" );
    }

    private static String format(LinearForm form, char variable) {
        StringBuilder result = new StringBuilder();
        if (!form.coefficient.isZero()) {
            if (form.coefficient.equals(Fraction.ONE)) result.append(variable);
            else if (form.coefficient.equals(Fraction.MINUS_ONE)) result.append('-').append(variable);
            else result.append(form.coefficient).append(variable);
        }
        if (!form.constant.isZero()) {
            if (!result.isEmpty() && form.constant.signum() > 0) result.append(" + ");
            else if (!result.isEmpty()) result.append(" - ");
            Fraction displayed = !result.isEmpty() && form.constant.signum() < 0 ? form.constant.negate() : form.constant;
            result.append(displayed);
        }
        return result.isEmpty() ? "0" : result.toString();
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replace('×', '*').replace('·', '*').replace('÷', '/').replace('−', '-')
                .replaceAll("\\s+", " ").trim();
    }

    private static boolean containsAny(String text, String... values) {
        for (String value : values) if (text.contains(value)) return true;
        return false;
    }

    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps,
                                             String answer, String similar) {
        return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true);
    }

    private record EquationParts(String left, String right, char variable) {}

    private record LinearForm(Fraction coefficient, Fraction constant) {
        static LinearForm constant(Fraction value) { return new LinearForm(Fraction.ZERO, value); }
        static LinearForm variable() { return new LinearForm(Fraction.ONE, Fraction.ZERO); }
        LinearForm add(LinearForm other) { return new LinearForm(coefficient.add(other.coefficient), constant.add(other.constant)); }
        LinearForm subtract(LinearForm other) { return new LinearForm(coefficient.subtract(other.coefficient), constant.subtract(other.constant)); }
        LinearForm negate() { return new LinearForm(coefficient.negate(), constant.negate()); }
        LinearForm multiply(LinearForm other) {
            if (!coefficient.isZero() && !other.coefficient.isZero()) throw new IllegalArgumentException("Wyrażenie nie jest liniowe.");
            Fraction newCoefficient = coefficient.multiply(other.constant).add(other.coefficient.multiply(constant));
            return new LinearForm(newCoefficient, constant.multiply(other.constant));
        }
        LinearForm divide(LinearForm other) {
            if (!other.coefficient.isZero() || other.constant.isZero()) throw new IllegalArgumentException("Nie można dzielić przez wyrażenie z x.");
            return new LinearForm(coefficient.divide(other.constant), constant.divide(other.constant));
        }
        Fraction at(Fraction x) { return coefficient.multiply(x).add(constant); }
    }

    private record Fraction(BigInteger numerator, BigInteger denominator) {
        static final Fraction ZERO = new Fraction(BigInteger.ZERO, BigInteger.ONE);
        static final Fraction ONE = new Fraction(BigInteger.ONE, BigInteger.ONE);
        static final Fraction MINUS_ONE = new Fraction(BigInteger.ONE.negate(), BigInteger.ONE);

        Fraction {
            if (denominator.signum() == 0) throw new IllegalArgumentException("Dzielenie przez zero.");
            if (denominator.signum() < 0) { numerator = numerator.negate(); denominator = denominator.negate(); }
            BigInteger gcd = numerator.gcd(denominator);
            numerator = numerator.divide(gcd);
            denominator = denominator.divide(gcd);
        }

        static Fraction decimal(String value) {
            BigDecimal decimal = new BigDecimal(value.replace(',', '.'));
            BigInteger denominator = BigInteger.TEN.pow(Math.max(0, decimal.scale()));
            return new Fraction(decimal.unscaledValue(), denominator);
        }

        Fraction add(Fraction other) { return new Fraction(numerator.multiply(other.denominator).add(other.numerator.multiply(denominator)), denominator.multiply(other.denominator)); }
        Fraction subtract(Fraction other) { return new Fraction(numerator.multiply(other.denominator).subtract(other.numerator.multiply(denominator)), denominator.multiply(other.denominator)); }
        Fraction multiply(Fraction other) { return new Fraction(numerator.multiply(other.numerator), denominator.multiply(other.denominator)); }
        Fraction divide(Fraction other) { return new Fraction(numerator.multiply(other.denominator), denominator.multiply(other.numerator)); }
        Fraction negate() { return new Fraction(numerator.negate(), denominator); }
        boolean isZero() { return numerator.signum() == 0; }
        int signum() { return numerator.signum(); }
        @Override public String toString() { return denominator.equals(BigInteger.ONE) ? numerator.toString() : numerator + "/" + denominator; }
    }

    private static final class Parser {
        private final String input;
        private final char variable;
        private int position;

        private Parser(String input, char variable) {
            this.input = input.replace(',', '.').replaceAll("\\s+", "");
            this.variable = variable;
        }

        static Optional<LinearForm> parse(String value, char variable) {
            try {
                Parser parser = new Parser(value, variable);
                LinearForm result = parser.expression();
                return parser.position == parser.input.length() ? Optional.of(result) : Optional.empty();
            } catch (IllegalArgumentException | ArithmeticException ignored) {
                return Optional.empty();
            }
        }

        private LinearForm expression() {
            LinearForm result = term();
            while (position < input.length()) {
                if (take('+')) result = result.add(term());
                else if (take('-')) result = result.subtract(term());
                else break;
            }
            return result;
        }

        private LinearForm term() {
            LinearForm result = unary();
            while (position < input.length()) {
                if (take('*')) result = result.multiply(unary());
                else if (take('/') || take(':')) result = result.divide(unary());
                else if (startsPrimary()) result = result.multiply(unary());
                else break;
            }
            return result;
        }

        private LinearForm unary() {
            if (take('+')) return unary();
            if (take('-')) return unary().negate();
            return primary();
        }

        private LinearForm primary() {
            if (take('(')) {
                LinearForm value = expression();
                if (!take(')')) throw new IllegalArgumentException("Brak nawiasu.");
                return value;
            }
            if (take(variable)) return LinearForm.variable();
            int start = position;
            boolean dot = false;
            while (position < input.length()) {
                char current = input.charAt(position);
                if (Character.isDigit(current)) position++;
                else if (current == '.' && !dot) { dot = true; position++; }
                else break;
            }
            if (start == position) throw new IllegalArgumentException("Oczekiwano liczby lub x.");
            return LinearForm.constant(Fraction.decimal(input.substring(start, position)));
        }

        private boolean startsPrimary() {
            if (position >= input.length()) return false;
            char current = input.charAt(position);
            return current == variable || current == '(' || Character.isDigit(current);
        }

        private boolean take(char expected) {
            if (position < input.length() && input.charAt(position) == expected) { position++; return true; }
            return false;
        }
    }
}
