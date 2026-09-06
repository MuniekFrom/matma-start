package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reguły algebry i zastosowań liczbowych dla starszych klas szkoły podstawowej. */
final class AdvancedAlgebraRuleSolver {
    private static final String N = "-?\\d+(?:[.,]\\d+)?";
    private static final Pattern POWER_CHAIN = Pattern.compile(
            "(\\d+)\\s*(?:\\^|do potęgi)\\s*(-?\\d+)\\s*([*/:])\\s*\\1\\s*(?:\\^|do potęgi)\\s*(-?\\d+)(?:\\s*([*/:])\\s*\\1\\s*(?:\\^|do potęgi)\\s*(-?\\d+))?");
    private static final Pattern SIMPLIFY_ROOT = Pattern.compile(
            "(?:uproszcz\\p{L}*\\s+)?(?:√|pierwiast\\p{L}*(?:\\s+kwadratow\\p{L}*)?\\s+z)\\s*(\\d+)");
    private static final Pattern EXPRESSION_VALUE = Pattern.compile(
            "(?:oblicz|wyznacz|podaj)\\p{L}*(?:\\s+wartość)?(?:\\s+wyrażenia)?\\s+([()0-9x.,+*/:\\s-]{1,100}?)\\s+dla\\s+x\\s*=\\s*(" + N + ")");
    private static final Pattern DIRECT_PRICE = Pattern.compile(
            "(" + N + ")\\s*(kg|g|l|m|sztuk\\p{L}*)?[^.!?]{0,55}?kosztuj\\p{L}*\\s+(" + N + ")\\s*zł[.!?,;:\\s-]*ile\\s+kosztuj\\p{L}*\\s+(" + N + ")\\s*(kg|g|l|m|sztuk\\p{L}*)?");
    private static final Pattern PERCENTAGE_POINTS = Pattern.compile(
            "(?:z|od)\\s*(" + N + ")\\s*%\\s*(?:do|na)\\s*(" + N + ")\\s*%.*?(?:punkt\\p{L}*\\s+procentow\\p{L}*|p\\.?p\\.?)");
    private static final Pattern POINT = Pattern.compile(
            "[a-z]?\\s*\\(\\s*(" + N + ")\\s*[,;]\\s*(" + N + ")\\s*\\)");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = powerLaws(raw, text);
        if (result != null) return result;
        result = simplifyRoot(raw, text);
        if (result != null) return result;
        result = expressionValue(raw, text);
        if (result != null) return result;
        result = directProportion(raw, text);
        if (result != null) return result;
        result = percentagePoints(raw, text);
        if (result != null) return result;
        return coordinateDistance(raw, text);
    }

    private MathHelpSolution powerLaws(String raw, String text) {
        Matcher matcher = POWER_CHAIN.matcher(text);
        if (!matcher.find()) return null;
        int base = Integer.parseInt(matcher.group(1));
        int exponent = Integer.parseInt(matcher.group(2));
        exponent = combineExponent(exponent, matcher.group(3), Integer.parseInt(matcher.group(4)));
        if (matcher.group(5) != null) {
            exponent = combineExponent(exponent, matcher.group(5), Integer.parseInt(matcher.group(6)));
        }
        if (base == 0 && exponent <= 0 || exponent < 0 || exponent > 18) return null;
        BigInteger result = BigInteger.valueOf(base).pow(exponent);
        return solution(raw, "POTĘGI", "Działania na potęgach o tej samej podstawie", List.of(
                "Przy mnożeniu potęg o tej samej podstawie dodaję wykładniki, a przy dzieleniu je odejmuję.",
                "Po połączeniu wykładników otrzymuję " + base + "^" + exponent + ".",
                "Obliczam: " + base + "^" + exponent + " = " + result + "."
        ), base + "^" + exponent + " = " + result, "Oblicz 3^5 · 3^2 : 3^4.");
    }

    private MathHelpSolution simplifyRoot(String raw, String text) {
        Matcher matcher = SIMPLIFY_ROOT.matcher(text);
        if (!matcher.find()) return null;
        int radicand = Integer.parseInt(matcher.group(1));
        if (radicand < 0 || radicand > 1_000_000) return null;
        int outside = 1;
        for (int candidate = (int) Math.sqrt(radicand); candidate >= 2; candidate--) {
            if (radicand % (candidate * candidate) == 0) {
                outside = candidate;
                break;
            }
        }
        int inside = radicand / (outside * outside);
        String answer = inside == 1 ? Integer.toString(outside)
                : outside == 1 ? "√" + inside
                : outside + "√" + inside;
        List<String> steps = new ArrayList<>();
        steps.add("Szukam największego kwadratu, który jest dzielnikiem liczby " + radicand + ".");
        if (outside == 1) {
            steps.add("Liczba " + radicand + " nie ma dzielnika będącego kwadratem większym od 1.");
        } else {
            steps.add("Rozkładam liczbę pod pierwiastkiem: " + radicand + " = " + outside + "² · " + inside + ".");
            steps.add("Wyłączam " + outside + " przed pierwiastek.");
        }
        steps.add("Najprostsza postać to " + answer + ".");
        return solution(raw, "PIERWIASTKI", "Upraszczanie pierwiastka kwadratowego", steps,
                answer, "Uprość √75.");
    }

    private MathHelpSolution expressionValue(String raw, String text) {
        Matcher matcher = EXPRESSION_VALUE.matcher(text);
        if (!matcher.find()) return null;
        String expression = matcher.group(1).trim();
        if (!expression.contains("x")) return null;
        BigDecimal x = decimal(matcher.group(2));
        String explicitMultiplication = expression
                .replaceAll("(?<=\\d)x", "*x")
                .replaceAll("x(?=\\d)", "x*")
                .replaceAll("(?<=\\))x", "*x")
                .replaceAll("x(?=\\()", "x*");
        String substituted = explicitMultiplication.replace("x", "(" + x.toPlainString() + ")");
        Optional<ArithmeticExpressionEvaluator.Result> evaluated = ArithmeticExpressionEvaluator.evaluate(substituted);
        if (evaluated.isEmpty()) return null;
        BigDecimal answer = evaluated.get().value();
        List<String> steps = new ArrayList<>();
        steps.add("Podstawiam x = " + format(x) + " do wyrażenia.");
        steps.add("Otrzymuję działanie: " + display(substituted) + ".");
        steps.addAll(evaluated.get().steps());
        steps.add("Wartość wyrażenia wynosi " + format(answer) + ".");
        return solution(raw, "WYRAŻENIA ALGEBRAICZNE", "Obliczanie wartości wyrażenia", steps,
                format(answer), "Oblicz wartość wyrażenia 2x + 7 dla x = 5.");
    }

    private MathHelpSolution directProportion(String raw, String text) {
        Matcher matcher = DIRECT_PRICE.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal sourceAmount = decimal(matcher.group(1));
        String sourceUnit = matcher.group(2);
        BigDecimal sourcePrice = decimal(matcher.group(3));
        BigDecimal targetAmount = decimal(matcher.group(4));
        String targetUnit = matcher.group(5);
        if (sourceAmount.signum() <= 0 || sourcePrice.signum() < 0 || targetAmount.signum() < 0) return null;
        if (sourceUnit != null && targetUnit != null && !compatibleUnits(sourceUnit, targetUnit)) return null;
        BigDecimal unitPrice = sourcePrice.divide(sourceAmount, 10, RoundingMode.HALF_UP);
        BigDecimal result = unitPrice.multiply(targetAmount);
        return solution(raw, "PROPORCJONALNOŚĆ", "Cena przy proporcjonalności prostej", List.of(
                "Najpierw obliczam cenę jednej jednostki: " + format(sourcePrice) + " ÷ " + format(sourceAmount) + " = " + format(unitPrice) + " zł.",
                "Mnożę cenę jednostkową przez szukaną ilość: " + format(unitPrice) + " · " + format(targetAmount) + ".",
                "Otrzymuję " + format(result) + " zł."
        ), format(result) + " zł", "4 kg owoców kosztują 28 zł. Ile kosztuje 6 kg?");
    }

    private MathHelpSolution percentagePoints(String raw, String text) {
        Matcher matcher = PERCENTAGE_POINTS.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal from = decimal(matcher.group(1));
        BigDecimal to = decimal(matcher.group(2));
        BigDecimal difference = to.subtract(from);
        return solution(raw, "PROCENTY", "Zmiana w punktach procentowych", List.of(
                "Punkty procentowe obliczam jako różnicę dwóch wartości procentowych.",
                format(to) + "% − " + format(from) + "% = " + format(difference) + " p.p."
        ), format(difference) + " p.p.", "Wynik wzrósł z 35% do 48%. O ile punktów procentowych?");
    }

    private MathHelpSolution coordinateDistance(String raw, String text) {
        if (!text.contains("odległo") || !text.contains("punkt")) return null;
        Matcher matcher = POINT.matcher(text);
        List<BigDecimal[]> points = new ArrayList<>();
        while (matcher.find() && points.size() < 2) {
            points.add(new BigDecimal[]{decimal(matcher.group(1)), decimal(matcher.group(2))});
        }
        if (points.size() != 2) return null;
        BigDecimal dx = points.get(1)[0].subtract(points.get(0)[0]);
        BigDecimal dy = points.get(1)[1].subtract(points.get(0)[1]);
        BigDecimal squared = dx.multiply(dx).add(dy.multiply(dy));
        double root = Math.sqrt(squared.doubleValue());
        BigDecimal distance = BigDecimal.valueOf(root).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros();
        String answer = isPerfectSquare(squared) ? format(distance) : "√" + format(squared);
        return solution(raw, "UKŁAD WSPÓŁRZĘDNYCH", "Odległość między punktami", List.of(
                "Obliczam różnice współrzędnych: Δx = " + format(dx) + ", Δy = " + format(dy) + ".",
                "Korzystam ze wzoru d = √((Δx)² + (Δy)²).",
                "d = √(" + format(dx.multiply(dx)) + " + " + format(dy.multiply(dy)) + ") = " + answer + "."
        ), answer, "Oblicz odległość punktów A(0, 0) i B(6, 8).");
    }

    private static int combineExponent(int current, String operator, int next) {
        return operator.equals("*") ? current + next : current - next;
    }

    private static boolean compatibleUnits(String first, String second) {
        if (first.equals(second)) return true;
        return first.startsWith("sztuk") && second.startsWith("sztuk");
    }

    private static boolean isPerfectSquare(BigDecimal value) {
        try {
            BigInteger integer = value.toBigIntegerExact();
            if (integer.signum() < 0) return false;
            BigInteger root = integer.sqrt();
            return root.multiply(root).equals(integer);
        } catch (ArithmeticException ignored) {
            return false;
        }
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value.replace(',', '.'));
    }

    private static String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private static String display(String value) {
        return value.replace('*', '·').replace('.', ',');
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replace('×', '*').replace('·', '*').replace('÷', '/').replace('−', '-')
                .replaceAll("\\s+", " ").trim();
    }

    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps,
                                             String answer, String similar) {
        return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true);
    }
}
