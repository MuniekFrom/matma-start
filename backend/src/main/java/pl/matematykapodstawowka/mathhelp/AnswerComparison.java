package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Compares complete answers. Fractions and converted units use exact rational arithmetic. */
final class AnswerComparison {
    enum Match { EQUAL, INCOMPLETE, DIFFERENT }
    private static final String DECIMAL = "\\d+(?:[.,]\\d+)?";
    private static final Pattern VALUE = Pattern.compile("(?<![\\p{L}\\d])[-+]?(?:\\d+\\s+\\d+\\s*/\\s*\\d+|"
            + DECIMAL + "(?:\\s*/\\s*[-+]?" + DECIMAL + ")?)(?![\\d])");
    private static final Pattern UNIT = Pattern.compile("(?iu)^\\s*(km/h|m/s|mm|cm|dm|km|m|mg|dag|kg|g|ml|l|zł|gr|h|godz\\.?|godzin\\p{L}*|min\\.?|minut\\p{L}*|s|sekund\\p{L}*|°c|°|%)(\\^?[23]|²|³)?(?![\\p{L}\\d])");
    private static final Pattern BARE_VARIABLE = Pattern.compile("(?iu)^\\s*([a-z])\\s*=");
    private static final Pattern SYMBOLIC = Pattern.compile("[<>≤≥√π^]|(?iu:\\d\\s*[xyzabc](?!\\p{L}))");

    private AnswerComparison() {}

    static Match compare(String expected, String given) {
        try {
            String e = normalize(expected), a = normalize(given);
            String expectedPolarity = polarity(e), givenPolarity = polarity(a);
            if (!expectedPolarity.equals(givenPolarity)) return Match.DIFFERENT;
            Matcher variable = BARE_VARIABLE.matcher(e), attemptVariable = BARE_VARIABLE.matcher(a);
            if (variable.find() && attemptVariable.find() && !variable.group(1).equals(attemptVariable.group(1))) return Match.DIFFERENT;
            e = finalAnswer(e);
            a = finalAnswer(a);
            if (e.equals(a)) return Match.EQUAL;
            // Expressions/inequalities cannot be reduced to a bag of their numbers.
            if (SYMBOLIC.matcher(e).find() || SYMBOLIC.matcher(a).find()) return Match.DIFFERENT;
            List<Quantity> wanted = quantities(e), actual = quantities(a);
            if (wanted.isEmpty() || wanted.size() != actual.size()) return Match.DIFFERENT;
            boolean incomplete = false;
            List<Quantity> remaining = new ArrayList<>(actual);
            for (Quantity target : wanted) {
                int found = -1;
                boolean missing = false;
                for (int i = 0; i < remaining.size(); i++) {
                    Quantity candidate = remaining.get(i);
                    if (target.dimension.equals(candidate.dimension) && target.value.equals(candidate.value)
                            && target.label.equals(candidate.label)) { found = i; missing = false; break; }
                    if (wanted.size() == 1 && candidate.label.isEmpty() && candidate.dimension.isEmpty()
                            && target.unscaled.equals(candidate.value)) { found = i; missing = !target.label.isEmpty() || !target.dimension.isEmpty(); }
                }
                if (found < 0) return Match.DIFFERENT;
                remaining.remove(found);
                incomplete |= missing;
            }
            return incomplete ? Match.INCOMPLETE : Match.EQUAL;
        } catch (ArithmeticException | IllegalArgumentException ignored) {
            return Match.DIFFERENT;
        }
    }

    private static List<Quantity> quantities(String text) {
        Matcher matcher = VALUE.matcher(text);
        List<Span> spans = new ArrayList<>();
        while (matcher.find()) spans.add(new Span(matcher.start(), matcher.end(), matcher.group()));
        if (spans.isEmpty()) return List.of();
        // Unknown assertions are not accepted merely because a number appears in them.
        String prefix = text.substring(0, spans.getFirst().start).trim();
        if (!prefix.isEmpty() && !prefix.matches("(?iu)(?:jest|są|ma|mam|razem(?: jest)?|łącznie(?: jest)?|pozostało|teraz jest|"
                + "średnia prędkość wynosi|łącznie trzeba zapłacić|reszta wynosi|wynik(?: wynosi)?|odpowiedź|"
                + "jest łącznie|tak|nie|ma łącznie)[\\s:,.]*")) return List.of();
        List<Quantity> result = new ArrayList<>();
        for (int i = 0; i < spans.size(); i++) {
            Span span = spans.get(i);
            Rational number = Rational.parse(span.text);
            String suffix = text.substring(span.end, i + 1 < spans.size() ? spans.get(i + 1).start : text.length()).trim();
            Matcher unitMatcher = UNIT.matcher(suffix);
            String dimension = "";
            Rational factor = Rational.ONE;
            if (unitMatcher.find()) {
                Unit unit = unit(unitMatcher.group(1), unitMatcher.group(2));
                dimension = unit.dimension;
                factor = unit.factor;
                suffix = suffix.substring(unitMatcher.end()).trim();
            }
            String label = suffix.replaceAll("(?iu)[.,;]+", " ").replaceAll("(?iu)\\b(?:i|oraz|a|więc|to)\\b", " ").trim().replaceAll("\\s+", " ");
            if (label.matches(".*[+*/=<>].*") || label.contains("-")) return List.of();
            if (!label.isEmpty()) label = MathNouns.key(label);
            result.add(new Quantity(number.multiply(factor), number, dimension, label));
        }
        return result;
    }

    private static Unit unit(String name, String powerText) {
        int power = powerText == null ? 1 : (powerText.contains("2") || powerText.equals("²") ? 2 : 3);
        String dimension;
        String factor;
        switch (name.replace(".", "")) {
            case "mm" -> { dimension = "length"; factor = "0.001"; }
            case "cm" -> { dimension = "length"; factor = "0.01"; }
            case "dm" -> { dimension = "length"; factor = "0.1"; }
            case "m" -> { dimension = "length"; factor = "1"; }
            case "km" -> { dimension = "length"; factor = "1000"; }
            case "mg" -> { dimension = "mass"; factor = "0.001"; }
            case "g" -> { dimension = "mass"; factor = "1"; }
            case "dag" -> { dimension = "mass"; factor = "10"; }
            case "kg" -> { dimension = "mass"; factor = "1000"; }
            case "ml" -> { dimension = "volume"; factor = "0.001"; }
            case "l" -> { dimension = "volume"; factor = "1"; }
            case "gr" -> { dimension = "money"; factor = "0.01"; }
            case "zł" -> { dimension = "money"; factor = "1"; }
            case "%" -> { dimension = "percent"; factor = "1"; }
            case "km/h" -> { dimension = "speed"; factor = "5/18"; }
            case "m/s" -> { dimension = "speed"; factor = "1"; }
            case "°c" -> { dimension = "temperature"; factor = "1"; }
            case "°" -> { dimension = "angle"; factor = "1"; }
            default -> {
                dimension = "time";
                factor = name.startsWith("h") || name.startsWith("godz") ? "3600" : name.startsWith("min") ? "60" : "1";
            }
        }
        if (power != 1 && !dimension.equals("length")) throw new IllegalArgumentException("Invalid unit exponent");
        return new Unit(dimension + power, Rational.parse(factor).pow(power));
    }

    private static String finalAnswer(String text) {
        String result = text.substring(text.lastIndexOf('\n') + 1).trim();
        result = result.replaceFirst("(?iu)^(?:odpowiedź|wynik)\\s*:\\s*", "");
        int equal = result.lastIndexOf('=');
        if (equal >= 0 && !result.matches(".*[<>≤≥].*")) result = result.substring(equal + 1).trim();
        return result;
    }

    private static String polarity(String text) {
        Matcher matcher = Pattern.compile("(?iu)\\b(tak|nie)\\b").matcher(text);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String normalize(String text) {
        return (text == null ? "" : text).toLowerCase(Locale.ROOT).replace('−', '-').replace('×', '*')
                .replace('·', '*').replace('÷', '/').replace(',', '.')
                .replaceAll("[\\t ]+", " ").replaceAll("[.!?]+$", "").trim();
    }

    private record Span(int start, int end, String text) {}
    private record Quantity(Rational value, Rational unscaled, String dimension, String label) {}
    private record Unit(String dimension, Rational factor) {}

    private record Rational(BigInteger numerator, BigInteger denominator) {
        static final Rational ONE = new Rational(BigInteger.ONE, BigInteger.ONE);
        Rational {
            if (denominator.signum() == 0) throw new ArithmeticException("Zero denominator");
            if (denominator.signum() < 0) { numerator = numerator.negate(); denominator = denominator.negate(); }
            BigInteger gcd = numerator.gcd(denominator);
            numerator = numerator.divide(gcd); denominator = denominator.divide(gcd);
        }
        static Rational parse(String value) {
            String text = value.trim().replace(',', '.');
            if (text.matches("[-+]?\\d+\\s+\\d+\\s*/\\s*\\d+")) {
                String[] pieces = text.split("\\s+", 2);
                Rational whole = parse(pieces[0]), part = parse(pieces[1]);
                BigInteger n = whole.numerator.abs().multiply(part.denominator).add(part.numerator);
                return new Rational(text.startsWith("-") ? n.negate() : n, part.denominator);
            }
            String[] fraction = text.split("/", -1);
            if (fraction.length == 2) {
                Rational n = parse(fraction[0]), d = parse(fraction[1]);
                return new Rational(n.numerator.multiply(d.denominator), n.denominator.multiply(d.numerator));
            }
            if (fraction.length != 1) throw new IllegalArgumentException("Invalid fraction");
            BigDecimal decimal = new BigDecimal(text);
            return new Rational(decimal.unscaledValue(), BigInteger.TEN.pow(Math.max(0, decimal.scale())));
        }
        Rational multiply(Rational other) { return new Rational(numerator.multiply(other.numerator), denominator.multiply(other.denominator)); }
        Rational pow(int exponent) { return new Rational(numerator.pow(exponent), denominator.pow(exponent)); }
    }
}
