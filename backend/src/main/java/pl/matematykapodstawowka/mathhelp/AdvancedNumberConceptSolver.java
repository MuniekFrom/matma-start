package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dodatkowe pojęcia liczbowe, procentowe i ciągi z programu klas 1-8. */
final class AdvancedNumberConceptSolver {
    private static final String N = "-?\\d+(?:[.,]\\d+)?";
    private static final Pattern OPPOSITE = Pattern.compile("liczb\\p{L}*\\s+przeciwn\\p{L}*\\s+do\\s+(" + N + ")");
    private static final Pattern ABSOLUTE = Pattern.compile("(?:wartość\\s+bezwzględn\\p{L}*\\s+(?:liczby\\s+)?|odległość\\s+)(" + N + ")(?:\\s+od\\s+zera)?");
    private static final Pattern DIGIT_VALUE = Pattern.compile("(?:wartość|wartości)[^\\d]{0,25}cyfr\\p{L}*\\s+(\\d)[^\\d]{0,30}liczb\\p{L}*\\s+(\\d+)");
    private static final Pattern REMAINDER = Pattern.compile("(?:podziel|dzielenie)[^\\d]*(\\d+)\\s+(?:przez|:)\\s*(\\d+).*?(?:reszt\\p{L}*|z\\s+resztą)");
    private static final Pattern COMPARE = Pattern.compile("porównaj\\s+(" + N + ")\\s+(?:i|oraz|z)\\s+(" + N + ")");
    private static final Pattern DECIMAL_TO_PERCENT = Pattern.compile("(?:zamień|zapisz)[^\\d-]*(" + N + ")[^%]{0,35}(?:na|jako)\\s+procent");
    private static final Pattern PERCENT_TO_FRACTION = Pattern.compile("(?:zamień|zapisz)[^\\d]*(" + N + ")\\s*%[^.!?]{0,35}(?:ułamek\\s+zwykły|ułamka\\s+zwykłego)");
    private static final Pattern FRACTION_TO_PERCENT = Pattern.compile("(?:zamień|zapisz)[^\\d]*(\\d+)\\s*/\\s*(\\d+)[^.!?]{0,35}(?:na|jako)\\s+procent");
    private static final Pattern WHAT_PERCENT = Pattern.compile("jaki\\s+procent\\s+(?:liczby\\s+)?(" + N + ")\\s+stanowi\\s+(" + N + ")");
    private static final Pattern WHAT_PERCENT_ALT = Pattern.compile("jakim\\s+procentem\\s+(?:liczby\\s+)?(" + N + ")\\s+(?:jest|stanowi)\\s+(?:liczba\\s+)?(" + N + ")");
    private static final Pattern WHOLE_FROM_PERCENT = Pattern.compile("(" + N + ")\\s*%\\s+(?:pewnej\\s+)?liczby\\s+(?:wynosi|to|jest\\s+równe?)\\s+(" + N + ")");
    private static final Pattern PERIODIC_DECIMAL = Pattern.compile("(?:zamień|zapisz|oblicz)[^\\d]*(\\d+)\\s*/\\s*(\\d+)[^.!?]{0,70}(?:rozwinięci\\p{L}*\\s+dziesiętn\\p{L}*|posta\\p{L}*\\s+dziesiętn\\p{L}*|ułam\\p{L}*\\s+dziesiętn\\p{L}*)");
    private static final Pattern SEQUENCE = Pattern.compile("(?:uzupełnij|kontynuuj|następn\\p{L}*|ciąg)[^\\d-]*(" + N + "(?:\\s*[,;]\\s*" + N + "){2,})(?:\\s*[,;]\\s*\\?)?");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = signedNumberConcepts(raw, text);
        if (result != null) return result;
        result = placeValueAndRemainder(raw, text);
        if (result != null) return result;
        result = comparisons(raw, text);
        if (result != null) return result;
        result = percentConversions(raw, text);
        if (result != null) return result;
        result = periodicDecimal(raw, text);
        if (result != null) return result;
        return sequence(raw, text);
    }

    private MathHelpSolution signedNumberConcepts(String raw, String text) {
        Matcher matcher = OPPOSITE.matcher(text);
        if (matcher.find()) {
            BigDecimal value = decimal(matcher.group(1)), result = value.negate();
            return solution(raw, "LICZBY ZE ZNAKIEM", "Liczba przeciwna", List.of(
                    "Liczby przeciwne mają taką samą odległość od zera i różne znaki.",
                    "Zmieniam znak liczby " + format(value) + ".",
                    "Liczbą przeciwną jest " + format(result) + "."
            ), format(result), "Podaj liczbę przeciwną do -18.");
        }
        matcher = ABSOLUTE.matcher(text);
        if (matcher.find()) {
            BigDecimal value = decimal(matcher.group(1)), result = value.abs();
            return solution(raw, "LICZBY ZE ZNAKIEM", "Wartość bezwzględna", List.of(
                    "Wartość bezwzględna oznacza odległość liczby od zera.",
                    "Odległość nie jest ujemna.",
                    "|" + format(value) + "| = " + format(result) + "."
            ), format(result), "Oblicz wartość bezwzględną liczby -23.");
        }
        return null;
    }

    private MathHelpSolution placeValueAndRemainder(String raw, String text) {
        Matcher matcher = DIGIT_VALUE.matcher(text);
        if (matcher.find()) {
            char digit = matcher.group(1).charAt(0);
            String number = matcher.group(2);
            int position = number.lastIndexOf(digit);
            if (position < 0) return null;
            int zeros = number.length() - position - 1;
            BigInteger result = BigInteger.valueOf(digit - '0').multiply(BigInteger.TEN.pow(zeros));
            return solution(raw, "SYSTEM DZIESIĄTKOWY", "Wartość cyfry w liczbie", List.of(
                    "Cyfra " + digit + " stoi na miejscu oddalonym o " + zeros + " pozycji od jedności.",
                    "Jej wartość to " + digit + " · 10^" + zeros + ".",
                    "W liczbie " + number + " cyfra " + digit + " ma wartość " + result + "."
            ), result.toString(), "Jaką wartość ma cyfra 7 w liczbie 3742?");
        }
        matcher = REMAINDER.matcher(text);
        if (matcher.find()) {
            BigInteger dividend = new BigInteger(matcher.group(1)), divisor = new BigInteger(matcher.group(2));
            if (divisor.signum() == 0) return null;
            BigInteger[] result = dividend.divideAndRemainder(divisor);
            return solution(raw, "DZIELENIE", "Dzielenie z resztą", List.of(
                    "Szukam największej wielokrotności " + divisor + " nieprzekraczającej " + dividend + ".",
                    divisor + " · " + result[0] + " = " + divisor.multiply(result[0]) + ".",
                    dividend + " = " + divisor + " · " + result[0] + " + " + result[1] + "."
            ), result[0] + " r. " + result[1], "Podziel 173 przez 12 z resztą.");
        }
        return null;
    }

    private MathHelpSolution comparisons(String raw, String text) {
        Matcher matcher = COMPARE.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal first = decimal(matcher.group(1)), second = decimal(matcher.group(2));
        String sign = first.compareTo(second) < 0 ? "<" : first.compareTo(second) > 0 ? ">" : "=";
        return solution(raw, "PORÓWNYWANIE LICZB", "Porównywanie liczb", List.of(
                "Porównuję najpierw części całkowite, a następnie kolejne cyfry po przecinku.",
                "W razie potrzeby dopisuję zera na końcu części dziesiętnej.",
                format(first) + " " + sign + " " + format(second) + "."
        ), format(first) + " " + sign + " " + format(second), "Porównaj 2,08 i 2,8.");
    }

    private MathHelpSolution percentConversions(String raw, String text) {
        Matcher matcher = PERCENT_TO_FRACTION.matcher(text);
        if (matcher.find()) {
            Fraction result = Fraction.fromDecimal(decimal(matcher.group(1))).divide(new Fraction(BigInteger.valueOf(100), BigInteger.ONE));
            return solution(raw, "PROCENTY I UŁAMKI", "Procent jako ułamek zwykły", List.of(
                    format(decimal(matcher.group(1))) + "% zapisuję jako liczbę podzieloną przez 100.",
                    "Otrzymuję ułamek i skracam go przez NWD licznika i mianownika.",
                    "Wynik: " + result + "."
            ), result.toString(), "Zamień 35% na ułamek zwykły.");
        }
        matcher = FRACTION_TO_PERCENT.matcher(text);
        if (matcher.find()) {
            BigDecimal numerator = decimal(matcher.group(1)), denominator = decimal(matcher.group(2));
            if (denominator.signum() == 0) return null;
            BigDecimal result = numerator.multiply(BigDecimal.valueOf(100)).divide(denominator, 10, RoundingMode.HALF_UP);
            return solution(raw, "PROCENTY I UŁAMKI", "Ułamek jako procent", List.of(
                    "Dzielę licznik przez mianownik.",
                    "Mnożę otrzymaną liczbę przez 100%.",
                    matcher.group(1) + "/" + matcher.group(2) + " = " + format(result) + "%."
            ), format(result) + "%", "Zamień 7/20 na procent.");
        }
        matcher = DECIMAL_TO_PERCENT.matcher(text);
        if (matcher.find()) {
            BigDecimal value = decimal(matcher.group(1)), result = value.multiply(BigDecimal.valueOf(100));
            return solution(raw, "PROCENTY I UŁAMKI", "Liczba dziesiętna jako procent", List.of(
                    "Aby zamienić liczbę na procent, mnożę ją przez 100%.",
                    format(value) + " · 100% = " + format(result) + "%."
            ), format(result) + "%", "Zamień 0,42 na procent.");
        }
        matcher = WHAT_PERCENT.matcher(text);
        boolean percentMatch = matcher.find();
        if (!percentMatch) {
            matcher = WHAT_PERCENT_ALT.matcher(text);
            percentMatch = matcher.find();
        }
        if (percentMatch) {
            BigDecimal whole = decimal(matcher.group(1)), part = decimal(matcher.group(2));
            if (whole.signum() == 0) return null;
            BigDecimal result = part.multiply(BigDecimal.valueOf(100)).divide(whole, 10, RoundingMode.HALF_UP);
            return solution(raw, "PROCENTY", "Jakim procentem jest część", List.of(
                    "Dzielę część przez całość: " + format(part) + " ÷ " + format(whole) + ".",
                    "Mnożę wynik przez 100%.",
                    "Część stanowi " + format(result) + "% całości."
            ), format(result) + "%", "Jaki procent liczby 120 stanowi 30?");
        }
        matcher = WHOLE_FROM_PERCENT.matcher(text);
        if (matcher.find()) {
            BigDecimal percent = decimal(matcher.group(1)), part = decimal(matcher.group(2));
            if (percent.signum() == 0) return null;
            BigDecimal result = part.multiply(BigDecimal.valueOf(100)).divide(percent, 10, RoundingMode.HALF_UP);
            return solution(raw, "PROCENTY", "Obliczanie całości z danego procentu", List.of(
                    format(percent) + "% całości ma wartość " + format(part) + ".",
                    "Jeden procent ma wartość " + format(part) + " ÷ " + format(percent) + ".",
                    "Całość: " + format(part) + " · 100 ÷ " + format(percent) + " = " + format(result) + "."
            ), format(result), "25% pewnej liczby wynosi 40. Oblicz tę liczbę.");
        }
        return null;
    }

    private MathHelpSolution periodicDecimal(String raw, String text) {
        Matcher matcher = PERIODIC_DECIMAL.matcher(text);
        if (!matcher.find()) return null;
        int numerator = Integer.parseInt(matcher.group(1)), denominator = Integer.parseInt(matcher.group(2));
        if (denominator == 0 || denominator > 500) return null;
        String result = decimalExpansion(numerator, denominator);
        return solution(raw, "UŁAMKI I ROZWINIĘCIA DZIESIĘTNE", "Rozwinięcie dziesiętne ułamka", List.of(
                "Dzielę licznik " + numerator + " przez mianownik " + denominator + ".",
                "Śledzę reszty z dzielenia; ponowne pojawienie się tej samej reszty rozpoczyna okres.",
                numerator + "/" + denominator + " = " + result + "."
        ), result, "Zapisz rozwinięcie dziesiętne ułamka 5/6.");
    }

    private MathHelpSolution sequence(String raw, String text) {
        Matcher matcher = SEQUENCE.matcher(text);
        if (!matcher.find() || !text.contains("?")) return null;
        String[] parts = matcher.group(1).split("\\s*[,;]\\s*");
        List<BigDecimal> values = new ArrayList<>();
        for (String part : parts) values.add(decimal(part));
        if (values.size() < 3 || values.get(0).signum() == 0) return null;
        BigDecimal ratio;
        try { ratio = values.get(1).divide(values.get(0), 10, RoundingMode.HALF_UP); }
        catch (ArithmeticException exception) { return null; }
        for (int i = 2; i < values.size(); i++) {
            if (values.get(i - 1).signum() == 0 || values.get(i - 1).multiply(ratio).compareTo(values.get(i)) != 0) return null;
        }
        BigDecimal next = values.get(values.size() - 1).multiply(ratio);
        return solution(raw, "CIĄGI I REGUŁY", "Ciąg o stałym ilorazie", List.of(
                "Sprawdzam, przez ile mnożony jest każdy wyraz: iloraz wynosi " + format(ratio) + ".",
                "Ta sama reguła zachodzi między wszystkimi podanymi wyrazami.",
                "Następny wyraz: " + format(values.get(values.size() - 1)) + " · " + format(ratio) + " = " + format(next) + "."
        ), format(next), "Uzupełnij ciąg: 3, 6, 12, 24, ?");
    }

    private static String decimalExpansion(int numerator, int denominator) {
        boolean negative = (numerator < 0) ^ (denominator < 0);
        long n = Math.abs((long) numerator), d = Math.abs((long) denominator);
        long integer = n / d, remainder = n % d;
        if (remainder == 0) return (negative ? "-" : "") + integer;
        StringBuilder decimals = new StringBuilder();
        Map<Long, Integer> seen = new LinkedHashMap<>();
        while (remainder != 0 && !seen.containsKey(remainder) && decimals.length() < 200) {
            seen.put(remainder, decimals.length());
            remainder *= 10;
            decimals.append(remainder / d);
            remainder %= d;
        }
        String fraction;
        if (remainder == 0) fraction = decimals.toString();
        else {
            int start = seen.get(remainder);
            fraction = decimals.substring(0, start) + "(" + decimals.substring(start) + ")";
        }
        return (negative ? "-" : "") + integer + "," + fraction;
    }

    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String normalize(String value) { return value.toLowerCase(Locale.ROOT).replace('−', '-').replaceAll("\\s+", " ").trim(); }
    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) {
        return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true);
    }

    private record Fraction(BigInteger numerator, BigInteger denominator) {
        Fraction {
            if (denominator.signum() == 0) throw new IllegalArgumentException("Mianownik nie może być zerem.");
            if (denominator.signum() < 0) { numerator = numerator.negate(); denominator = denominator.negate(); }
            BigInteger gcd = numerator.gcd(denominator);
            numerator = numerator.divide(gcd); denominator = denominator.divide(gcd);
        }
        static Fraction fromDecimal(BigDecimal value) {
            return new Fraction(value.unscaledValue(), BigInteger.TEN.pow(Math.max(0, value.scale())));
        }
        Fraction divide(Fraction other) { return new Fraction(numerator.multiply(other.denominator), denominator.multiply(other.numerator)); }
        @Override public String toString() { return denominator.equals(BigInteger.ONE) ? numerator.toString() : numerator + "/" + denominator; }
    }
}
