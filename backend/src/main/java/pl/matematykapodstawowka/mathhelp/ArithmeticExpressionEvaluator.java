package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class ArithmeticExpressionEvaluator {
    private final String input;
    private final List<String> steps = new ArrayList<>();
    private int position;

    private ArithmeticExpressionEvaluator(String input) {
        this.input = input.replace(',', '.').replace('×', '*').replace('·', '*').replace('÷', '/');
    }

    static Optional<Result> evaluate(String input) {
        try {
            ArithmeticExpressionEvaluator parser = new ArithmeticExpressionEvaluator(input);
            BigDecimal value = parser.parseExpression();
            parser.skipSpaces();
            if (parser.position != parser.input.length()) return Optional.empty();
            return Optional.of(new Result(value.stripTrailingZeros(), List.copyOf(parser.steps)));
        } catch (IllegalArgumentException | ArithmeticException ignored) {
            return Optional.empty();
        }
    }

    private BigDecimal parseExpression() {
        BigDecimal left = parseTerm();
        while (true) {
            skipSpaces();
            if (match('+')) {
                BigDecimal right = parseTerm();
                left = calculate(left, '+', right);
            } else if (match('-')) {
                BigDecimal right = parseTerm();
                left = calculate(left, '-', right);
            } else {
                return left;
            }
        }
    }

    private BigDecimal parseTerm() {
        BigDecimal left = parseUnary();
        while (true) {
            skipSpaces();
            if (match('*')) {
                BigDecimal right = parseUnary();
                left = calculate(left, '*', right);
            } else if (match('/') || match(':')) {
                BigDecimal right = parseUnary();
                left = calculate(left, '/', right);
            } else {
                return left;
            }
        }
    }

    private BigDecimal parseUnary() {
        skipSpaces();
        if (match('+')) return parseUnary();
        if (match('-')) return parseUnary().negate();
        return parsePrimary();
    }

    private BigDecimal parsePrimary() {
        skipSpaces();
        if (match('(')) {
            BigDecimal value = parseExpression();
            skipSpaces();
            if (!match(')')) throw new IllegalArgumentException("Brak zamknięcia nawiasu.");
            return value;
        }

        int start = position;
        boolean decimalPointSeen = false;
        while (position < input.length()) {
            char current = input.charAt(position);
            if (Character.isDigit(current)) {
                position++;
            } else if (current == '.' && !decimalPointSeen) {
                decimalPointSeen = true;
                position++;
            } else {
                break;
            }
        }
        if (start == position) throw new IllegalArgumentException("Oczekiwano liczby.");
        return new BigDecimal(input.substring(start, position));
    }

    private BigDecimal calculate(BigDecimal left, char operator, BigDecimal right) {
        BigDecimal result = switch (operator) {
            case '+' -> left.add(right);
            case '-' -> left.subtract(right);
            case '*' -> left.multiply(right);
            case '/' -> {
                if (right.signum() == 0) throw new ArithmeticException("Dzielenie przez zero.");
                yield left.divide(right, 10, RoundingMode.HALF_UP);
            }
            default -> throw new IllegalArgumentException("Nieznany operator.");
        };
        result = result.stripTrailingZeros();
        steps.add(format(left) + " " + display(operator) + " " + format(right) + " = " + format(result) + ".");
        return result;
    }

    private boolean match(char expected) {
        if (position < input.length() && input.charAt(position) == expected) {
            position++;
            return true;
        }
        return false;
    }

    private void skipSpaces() {
        while (position < input.length() && Character.isWhitespace(input.charAt(position))) position++;
    }

    private static String display(char operator) {
        return switch (operator) {
            case '*' -> "·";
            case '/' -> "÷";
            default -> Character.toString(operator);
        };
    }

    private static String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    record Result(BigDecimal value, List<String> steps) {}
}
