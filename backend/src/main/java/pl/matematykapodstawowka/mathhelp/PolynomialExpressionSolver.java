package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dokładne przekształcenia wielomianów jednej zmiennej dla klas 7-8. */
final class PolynomialExpressionSolver {
    private static final Pattern COMMAND = Pattern.compile(
            "(?:uproś\\p{L}*|zredukuj\\p{L}*|rozwiń\\p{L}*|pomnóż\\p{L}*|oblicz\\s+iloczyn)\\s*(?:wyrażeni\\p{L}*|nawias\\p{L}*)?\\s*:?\\s*(.+)");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        Matcher matcher = COMMAND.matcher(text);
        if (!matcher.find()) return null;
        String expression = matcher.group(1).replaceAll("[.?]+$", "").trim();
        if (!expression.contains("x") || expression.contains("=")) return null;
        try {
            Polynomial result = new Parser(expression).parse();
            String answer = result.format();
            return new MathHelpSolution(
                    "WYRAŻENIA ALGEBRAICZNE",
                    "Upraszczanie wyrażenia algebraicznego",
                    List.of(
                            "Usuwam nawiasy zgodnie z prawem rozdzielności mnożenia.",
                            "Mnożę współczynniki i dodaję wykładniki przy jednakowych zmiennych.",
                            "Łączę wyrazy podobne, czyli składniki z taką samą potęgą x.",
                            "Po uporządkowaniu otrzymuję: " + answer + "."
                    ),
                    SolutionOptionMatcher.attach(raw, answer),
                    "Uprość 2(x + 4) + 3(x - 1).",
                    true
            );
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replace('×', '*').replace('·', '*').replace('÷', '/')
                .replace('−', '-').replace('²', '2').replace('³', '3').replace('⁴', '4')
                .replaceAll("x([234])", "x^$1")
                .replaceAll("\\s+", " ").trim();
    }

    private static final class Parser {
        private final String input;
        private int position;

        private Parser(String input) {
            this.input = input.replace(" ", "").replace(',', '.');
        }

        private Polynomial parse() {
            Polynomial value = expression();
            if (position != input.length()) throw new IllegalArgumentException("Nieobsługiwany zapis");
            return value;
        }

        private Polynomial expression() {
            Polynomial value = term();
            while (position < input.length()) {
                if (take('+')) value = value.add(term());
                else if (take('-')) value = value.subtract(term());
                else break;
            }
            return value;
        }

        private Polynomial term() {
            Polynomial value = factor();
            while (position < input.length()) {
                if (take('*')) value = value.multiply(factor());
                else if (take('/')) value = value.divideByConstant(factor());
                else if (startsPrimary(peek())) value = value.multiply(factor());
                else break;
            }
            return value;
        }

        private Polynomial factor() {
            Polynomial value;
            if (take('+')) value = factor();
            else if (take('-')) value = factor().negate();
            else if (take('(')) {
                value = expression();
                require(')');
            } else if (take('x')) {
                value = Polynomial.variable();
            } else {
                value = Polynomial.constant(number());
            }
            if (take('^')) {
                int exponent = integer();
                if (exponent < 0 || exponent > 4) throw new IllegalArgumentException("Za duży stopień");
                value = value.pow(exponent);
            }
            return value;
        }

        private BigDecimal number() {
            int start = position;
            boolean dot = false;
            while (position < input.length()) {
                char current = input.charAt(position);
                if (Character.isDigit(current)) position++;
                else if (current == '.' && !dot) { dot = true; position++; }
                else break;
            }
            if (start == position) throw new IllegalArgumentException("Brak liczby");
            return new BigDecimal(input.substring(start, position));
        }

        private int integer() {
            int start = position;
            while (position < input.length() && Character.isDigit(input.charAt(position))) position++;
            if (start == position) throw new IllegalArgumentException("Brak wykładnika");
            return Integer.parseInt(input.substring(start, position));
        }

        private boolean take(char expected) {
            if (position < input.length() && input.charAt(position) == expected) { position++; return true; }
            return false;
        }

        private void require(char expected) {
            if (!take(expected)) throw new IllegalArgumentException("Brak nawiasu");
        }

        private char peek() { return position < input.length() ? input.charAt(position) : '\0'; }
        private static boolean startsPrimary(char value) { return value == '(' || value == 'x' || Character.isDigit(value) || value == '.'; }
    }

    private static final class Polynomial {
        private static final int MAX_DEGREE = 4;
        private final BigDecimal[] coefficients;

        private Polynomial(BigDecimal[] coefficients) { this.coefficients = coefficients; }

        private static Polynomial constant(BigDecimal value) {
            BigDecimal[] result = zeros();
            result[0] = value;
            return new Polynomial(result);
        }

        private static Polynomial variable() {
            BigDecimal[] result = zeros();
            result[1] = BigDecimal.ONE;
            return new Polynomial(result);
        }

        private Polynomial add(Polynomial other) {
            BigDecimal[] result = zeros();
            for (int i = 0; i <= MAX_DEGREE; i++) result[i] = coefficients[i].add(other.coefficients[i]);
            return new Polynomial(result);
        }

        private Polynomial subtract(Polynomial other) { return add(other.negate()); }

        private Polynomial negate() {
            BigDecimal[] result = zeros();
            for (int i = 0; i <= MAX_DEGREE; i++) result[i] = coefficients[i].negate();
            return new Polynomial(result);
        }

        private Polynomial multiply(Polynomial other) {
            BigDecimal[] result = zeros();
            for (int i = 0; i <= MAX_DEGREE; i++) {
                for (int j = 0; j <= MAX_DEGREE; j++) {
                    if (coefficients[i].signum() == 0 || other.coefficients[j].signum() == 0) continue;
                    if (i + j > MAX_DEGREE) throw new IllegalArgumentException("Za duży stopień");
                    result[i + j] = result[i + j].add(coefficients[i].multiply(other.coefficients[j]));
                }
            }
            return new Polynomial(result);
        }

        private Polynomial divideByConstant(Polynomial divisor) {
            for (int degree = 1; degree <= MAX_DEGREE; degree++) {
                if (divisor.coefficients[degree].signum() != 0) throw new IllegalArgumentException("Dzielenie przez wielomian");
            }
            BigDecimal value = divisor.coefficients[0];
            if (value.signum() == 0) throw new IllegalArgumentException("Dzielenie przez zero");
            BigDecimal[] result = zeros();
            for (int degree = 0; degree <= MAX_DEGREE; degree++) {
                result[degree] = coefficients[degree].divide(value, 12, RoundingMode.HALF_UP).stripTrailingZeros();
            }
            return new Polynomial(result);
        }

        private Polynomial pow(int exponent) {
            Polynomial result = constant(BigDecimal.ONE);
            for (int i = 0; i < exponent; i++) result = result.multiply(this);
            return result;
        }

        private String format() {
            StringBuilder result = new StringBuilder();
            for (int degree = MAX_DEGREE; degree >= 0; degree--) {
                BigDecimal coefficient = coefficients[degree].stripTrailingZeros();
                if (coefficient.signum() == 0) continue;
                boolean first = result.isEmpty();
                if (!first) result.append(coefficient.signum() < 0 ? " - " : " + ");
                else if (coefficient.signum() < 0) result.append('-');
                BigDecimal absolute = coefficient.abs();
                if (degree == 0 || absolute.compareTo(BigDecimal.ONE) != 0) result.append(number(absolute));
                if (degree > 0) {
                    result.append('x');
                    if (degree > 1) result.append(superscript(degree));
                }
            }
            return result.isEmpty() ? "0" : result.toString();
        }

        private static BigDecimal[] zeros() {
            BigDecimal[] result = new BigDecimal[MAX_DEGREE + 1];
            for (int i = 0; i < result.length; i++) result[i] = BigDecimal.ZERO;
            return result;
        }

        private static String number(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
        private static char superscript(int degree) { return switch (degree) { case 2 -> '²'; case 3 -> '³'; case 4 -> '⁴'; default -> throw new IllegalArgumentException(); }; }
    }
}
