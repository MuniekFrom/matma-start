package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reguły liczbowe i ułamkowe wynikające ze spisu treści klas 1-8. */
final class AdvancedNumberRuleSolver {
    private static final String N = "-?\\d+(?:[.,]\\d+)?";
    private static final Pattern ROUND = Pattern.compile("zaokrągl\\p{L}*[^\\d-]*(" + N + ").*?do\\s+(jedności|dziesiątek|setek|tysięcy|części\\s+dziesiątych|części\\s+setnych|dziesiątych|setnych)");
    private static final Pattern FACTOR = Pattern.compile("(?:rozłóż|rozkład)[^\\d]*(\\d+)[^\\d]*(?:czynniki pierwsze|czynników pierwszych)");
    private static final Pattern DIVISORS = Pattern.compile("(?:wypisz|znajdź|podaj)[^\\d]*(?:wszystkie\\s+)?dzielniki[^\\d]*(\\d+)");
    private static final Pattern PRIME = Pattern.compile("czy\\s+(\\d+)\\s+(?:jest\\s+)?liczbą\\s+pierwszą");
    private static final Pattern MIXED_TO_IMPROPER = Pattern.compile("(\\d+)\\s+(\\d+)\\s*/\\s*(\\d+).*?(?:ułamek niewłaściwy|niewłaściw)");
    private static final Pattern IMPROPER_TO_MIXED = Pattern.compile("(\\d+)\\s*/\\s*(\\d+).*?(?:liczbę mieszaną|postać mieszaną|wyłącz\\p{L}* całości)");
    private static final Pattern DECIMAL_TO_FRACTION = Pattern.compile("(?:zamień|zapisz)[^\\d]*(" + N + ")[^\\d]*(?:ułamek zwykły|ułamka zwykłego)");
    private static final Pattern FRACTION_TO_DECIMAL = Pattern.compile("(?:zamień|zapisz)[^\\d]*(\\d+)\\s*/\\s*(\\d+)[^\\d]*(?:ułamek dziesiętny|postać dziesiętną)");
    private static final Pattern COMPARE_FRACTIONS = Pattern.compile("porównaj[^\\d]*(\\d+)\\s*/\\s*(\\d+)[^\\d]+(\\d+)\\s*/\\s*(\\d+)");
    private static final Pattern TIME_RANGE = Pattern.compile("(?:od\\s+)?([01]?\\d|2[0-3])[:.]([0-5]\\d)\\s+(?:do|—|-)\\s+([01]?\\d|2[0-3])[:.]([0-5]\\d)");
    private static final Pattern SCIENTIFIC_FROM = Pattern.compile("(?:zapisz|przedstaw)[^\\d]*(" + N + ")[^\\d]*(?:notacji wykładniczej|notacji naukowej)");
    private static final Pattern SCIENTIFIC_TO = Pattern.compile("(" + N + ")\\s*(?:[·*x×]\\s*)?10\\s*(?:\\^|do potęgi)\\s*(-?\\d+)");
    private static final Pattern AREA_VOLUME_UNIT = Pattern.compile("(" + N + ")\\s*(mm|cm|m|km)(?:\\^?([23])|([²³]))\\s*(?:to|=|zamień\\s+na|ile\\s+(?:to|jest)?)\\s*(mm|cm|m|km)(?:\\^?([23])|([²³]))");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = rounding(raw, text);
        if (result != null) return result;
        result = numberProperties(raw, text);
        if (result != null) return result;
        result = fractions(raw, text);
        if (result != null) return result;
        result = elapsedTime(raw, text);
        if (result != null) return result;
        result = scientificNotation(raw, text);
        if (result != null) return result;
        return areaVolumeUnits(raw, text);
    }

    private MathHelpSolution rounding(String raw, String text) {
        Matcher m = ROUND.matcher(text);
        if (!m.find()) return null;
        BigDecimal value = decimal(m.group(1));
        String place = m.group(2);
        int scale;
        BigDecimal rounded;
        if (place.contains("setnych")) { scale = 2; rounded = value.setScale(scale, RoundingMode.HALF_UP); }
        else if (place.contains("dziesiątych")) { scale = 1; rounded = value.setScale(scale, RoundingMode.HALF_UP); }
        else {
            int zeros = place.equals("jedności") ? 0 : place.equals("dziesiątek") ? 1 : place.equals("setek") ? 2 : 3;
            BigDecimal factor = BigDecimal.TEN.pow(zeros);
            rounded = value.divide(factor, 0, RoundingMode.HALF_UP).multiply(factor);
        }
        return solution(raw, "LICZBY", "Zaokrąglanie", List.of(
                "Ustalam miejsce zaokrąglenia: " + place + ".",
                "Sprawdzam pierwszą odrzucaną cyfrę: 0–4 pozostawia cyfrę, a 5–9 ją zwiększa.",
                "Otrzymuję " + format(rounded) + "."
        ), format(rounded), "Zaokrąglij 3476 do setek.");
    }

    private MathHelpSolution numberProperties(String raw, String text) {
        Matcher m = FACTOR.matcher(text);
        if (m.find()) {
            int value = Integer.parseInt(m.group(1));
            if (value < 2) return null;
            List<Integer> factors = primeFactors(value);
            String answer = factors.stream().map(String::valueOf).reduce((a, b) -> a + " · " + b).orElse("");
            return solution(raw, "WŁASNOŚCI LICZB", "Rozkład na czynniki pierwsze", List.of(
                    "Dzielę kolejno przez najmniejsze możliwe liczby pierwsze.",
                    "Otrzymane czynniki to: " + answer + ".",
                    "Kontrola: ich iloczyn wynosi " + value + "."
            ), answer, "Rozłóż 180 na czynniki pierwsze.");
        }
        m = DIVISORS.matcher(text);
        if (m.find()) {
            int value = Integer.parseInt(m.group(1));
            if (value <= 0 || value > 1_000_000) return null;
            List<Integer> divisors = divisors(value);
            String answer = divisors.stream().map(String::valueOf).reduce((a, b) -> a + ", " + b).orElse("");
            return solution(raw, "WŁASNOŚCI LICZB", "Dzielniki liczby", List.of(
                    "Szukam par liczb, których iloczyn jest równy " + value + ".",
                    "Każdy element takiej pary jest dzielnikiem.",
                    "Dzielniki: " + answer + "."
            ), answer, "Wypisz wszystkie dzielniki liczby 36.");
        }
        m = PRIME.matcher(text);
        if (m.find()) {
            int value = Integer.parseInt(m.group(1));
            boolean prime = isPrime(value);
            String answer = prime ? "tak" : "nie";
            String reason = prime ? "Nie ma dzielników innych niż 1 i " + value + "." : "Ma dzielnik inny niż 1 i ona sama.";
            return solution(raw, "WŁASNOŚCI LICZB", "Liczba pierwsza czy złożona", List.of(
                    "Sprawdzam dzielniki nie większe niż √" + value + ".",
                    reason,
                    prime ? value + " jest liczbą pierwszą." : value + " nie jest liczbą pierwszą."
            ), answer, "Czy 97 jest liczbą pierwszą?");
        }
        return null;
    }

    private MathHelpSolution fractions(String raw, String text) {
        Matcher m = MIXED_TO_IMPROPER.matcher(text);
        if (m.find()) {
            BigInteger whole = new BigInteger(m.group(1)), numerator = new BigInteger(m.group(2)), denominator = new BigInteger(m.group(3));
            if (denominator.signum() == 0 || numerator.compareTo(denominator) >= 0) return null;
            BigInteger result = whole.multiply(denominator).add(numerator);
            String answer = result + "/" + denominator;
            return solution(raw, "UŁAMKI", "Liczba mieszana na ułamek niewłaściwy", List.of(
                    "Mnożę całości przez mianownik: " + whole + " · " + denominator + ".",
                    "Dodaję licznik: " + whole + " · " + denominator + " + " + numerator + " = " + result + ".",
                    "Mianownik pozostaje bez zmian: " + answer + "."
            ), answer, "Zamień 3 2/5 na ułamek niewłaściwy.");
        }
        m = IMPROPER_TO_MIXED.matcher(text);
        if (m.find()) {
            BigInteger numerator = new BigInteger(m.group(1)), denominator = new BigInteger(m.group(2));
            if (denominator.signum() == 0 || numerator.compareTo(denominator) < 0) return null;
            BigInteger[] division = numerator.divideAndRemainder(denominator);
            String answer = division[1].signum() == 0 ? division[0].toString() : division[0] + " " + division[1] + "/" + denominator;
            return solution(raw, "UŁAMKI", "Ułamek niewłaściwy na liczbę mieszaną", List.of(
                    "Dzielę licznik przez mianownik: " + numerator + " ÷ " + denominator + ".",
                    "Iloraz " + division[0] + " to liczba całości, a reszta " + division[1] + " jest nowym licznikiem.",
                    "Otrzymuję " + answer + "."
            ), answer, "Zamień 17/5 na liczbę mieszaną.");
        }
        m = FRACTION_TO_DECIMAL.matcher(text);
        if (m.find()) {
            BigDecimal numerator = new BigDecimal(m.group(1)), denominator = new BigDecimal(m.group(2));
            if (denominator.signum() == 0) return null;
            BigDecimal result = numerator.divide(denominator, 12, RoundingMode.HALF_UP).stripTrailingZeros();
            return solution(raw, "UŁAMKI", "Ułamek zwykły na zapis dziesiętny", List.of(
                    "Kreska ułamkowa oznacza dzielenie.",
                    m.group(1) + " ÷ " + m.group(2) + " = " + format(result) + ".",
                    "Zapis dziesiętny to " + format(result) + "."
            ), format(result), "Zamień 7/20 na ułamek dziesiętny.");
        }
        m = DECIMAL_TO_FRACTION.matcher(text);
        if (m.find() && (m.group(1).contains(",") || m.group(1).contains("."))) {
            BigDecimal value = decimal(m.group(1));
            BigInteger denominator = BigInteger.TEN.pow(Math.max(0, value.scale()));
            BigInteger numerator = value.movePointRight(Math.max(0, value.scale())).toBigIntegerExact();
            BigInteger gcd = numerator.abs().gcd(denominator);
            numerator = numerator.divide(gcd); denominator = denominator.divide(gcd);
            String answer = denominator.equals(BigInteger.ONE) ? numerator.toString() : numerator + "/" + denominator;
            return solution(raw, "UŁAMKI", "Ułamek dziesiętny na zwykły", List.of(
                    "Usuwam przecinek i zapisuję odpowiednią potęgę 10 w mianowniku.",
                    "Otrzymany ułamek skracam przez największy wspólny dzielnik.",
                    format(value) + " = " + answer + "."
            ), answer, "Zamień 0,375 na ułamek zwykły.");
        }
        m = COMPARE_FRACTIONS.matcher(text);
        if (m.find()) {
            Rational left = new Rational(m.group(1), m.group(2)), right = new Rational(m.group(3), m.group(4));
            int comparison = left.compareTo(right);
            String sign = comparison < 0 ? "<" : comparison > 0 ? ">" : "=";
            String answer = left + " " + sign + " " + right;
            return solution(raw, "UŁAMKI", "Porównywanie ułamków", List.of(
                    "Porównuję iloczyny krzyżowe: " + left.numerator + " · " + right.denominator + " oraz " + right.numerator + " · " + left.denominator + ".",
                    "Są to odpowiednio " + left.numerator.multiply(right.denominator) + " i " + right.numerator.multiply(left.denominator) + ".",
                    "Zatem " + answer + "."
            ), answer, "Porównaj 5/6 i 7/9.");
        }
        return null;
    }

    private MathHelpSolution elapsedTime(String raw, String text) {
        if (!containsAny(text, "ile czasu", "jak długo", "czas trwania", "minęło")) return null;
        Matcher m = TIME_RANGE.matcher(text);
        if (!m.find()) return null;
        LocalTime start = LocalTime.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
        LocalTime end = LocalTime.of(Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)));
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < 0) minutes += 24 * 60;
        long hours = minutes / 60, remaining = minutes % 60;
        String answer = (hours > 0 ? hours + " h " : "") + remaining + " min";
        return solution(raw, "CZAS", "Obliczanie czasu trwania", List.of(
                "Zapisuję obie godziny na osi czasu.",
                "Od " + start + " do " + end + " upływa łącznie " + minutes + " minut.",
                "To " + answer + "."
        ), answer, "Ile czasu minęło od 8:35 do 11:10?");
    }

    private MathHelpSolution scientificNotation(String raw, String text) {
        Matcher m = SCIENTIFIC_FROM.matcher(text);
        if (m.find()) {
            BigDecimal value = decimal(m.group(1));
            if (value.signum() == 0) return solution(raw, "POTĘGI", "Notacja wykładnicza", List.of("Liczba 0 pozostaje zerem.", "Nie wyznaczam dla niej niezerowej mantysy.", "Wynik to 0."), "0", "Zapisz 4500000 w notacji wykładniczej.");
            BigDecimal stripped = value.abs().stripTrailingZeros();
            int exponent = stripped.precision() - stripped.scale() - 1;
            BigDecimal mantissa = value.movePointLeft(exponent).stripTrailingZeros();
            String answer = format(mantissa) + " · 10^" + exponent;
            return solution(raw, "POTĘGI", "Notacja wykładnicza", List.of(
                    "Przesuwam przecinek tak, aby przed nim została jedna niezerowa cyfra.",
                    "Przesunięcie o " + Math.abs(exponent) + " miejsc daje wykładnik " + exponent + ".",
                    "Otrzymuję " + answer + "."
            ), answer, "Zapisz 0,00072 w notacji wykładniczej.");
        }
        if (containsAny(text, "zapisz dziesiętnie", "postać dziesiętną", "zwykłej postaci")) {
            m = SCIENTIFIC_TO.matcher(text);
            if (m.find()) {
                BigDecimal mantissa = decimal(m.group(1)); int exponent = Integer.parseInt(m.group(2));
                BigDecimal result = mantissa.scaleByPowerOfTen(exponent);
                return solution(raw, "POTĘGI", "Notacja wykładnicza na dziesiętną", List.of(
                        "Wykładnik " + exponent + " mówi, o ile miejsc przesuwam przecinek.",
                        "Dla dodatniego wykładnika przesuwam w prawo, dla ujemnego w lewo.",
                        format(mantissa) + " · 10^" + exponent + " = " + format(result) + "."
                ), format(result), "Zapisz dziesiętnie 3,2 · 10^5.");
            }
        }
        return null;
    }

    private MathHelpSolution areaVolumeUnits(String raw, String text) {
        Matcher m = AREA_VOLUME_UNIT.matcher(text);
        if (!m.find()) return null;
        int sourcePower = power(m.group(3), m.group(4)), targetPower = power(m.group(6), m.group(7));
        if (sourcePower != targetPower) return null;
        BigDecimal source = lengthFactor(m.group(2)).pow(sourcePower);
        BigDecimal target = lengthFactor(m.group(5)).pow(targetPower);
        BigDecimal value = decimal(m.group(1));
        BigDecimal result = value.multiply(source).divide(target, 16, RoundingMode.HALF_UP).stripTrailingZeros();
        String suffix = sourcePower == 2 ? "²" : "³";
        return solution(raw, sourcePower == 2 ? "JEDNOSTKI POLA" : "JEDNOSTKI OBJĘTOŚCI", "Zamiana jednostek", List.of(
                "Przelicznik długości podnoszę do potęgi " + sourcePower + ".",
                "Zamieniam wartość z " + m.group(2) + suffix + " na " + m.group(5) + suffix + ".",
                "Otrzymuję " + format(result) + " " + m.group(5) + suffix + "."
        ), format(result) + " " + m.group(5) + suffix, "Zamień 2 m² na cm².");
    }

    private static List<Integer> primeFactors(int value) { List<Integer> result = new ArrayList<>(); int n = value; for (int p = 2; p * p <= n; p++) while (n % p == 0) { result.add(p); n /= p; } if (n > 1) result.add(n); return result; }
    private static List<Integer> divisors(int value) { List<Integer> low = new ArrayList<>(), high = new ArrayList<>(); for (int i = 1; i * i <= value; i++) if (value % i == 0) { low.add(i); if (i * i != value) high.add(0, value / i); } low.addAll(high); return low; }
    private static boolean isPrime(int n) { if (n < 2) return false; if (n % 2 == 0) return n == 2; for (int i = 3; i * i <= n; i += 2) if (n % i == 0) return false; return true; }
    private static int power(String ascii, String unicode) { if (ascii != null) return Integer.parseInt(ascii); return "²".equals(unicode) ? 2 : 3; }
    private static BigDecimal lengthFactor(String unit) { return switch (unit) { case "mm" -> new BigDecimal("0.001"); case "cm" -> new BigDecimal("0.01"); case "km" -> new BigDecimal("1000"); default -> BigDecimal.ONE; }; }
    private static boolean containsAny(String text, String... values) { for (String value : values) if (text.contains(value)) return true; return false; }
    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String normalize(String value) { return value.toLowerCase(Locale.ROOT).replace('×', '*').replace('·', '*').replace('−', '-').replaceAll("\\s+", " ").trim(); }
    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) { return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true); }

    private record Rational(BigInteger numerator, BigInteger denominator) implements Comparable<Rational> {
        Rational(String numerator, String denominator) { this(new BigInteger(numerator), new BigInteger(denominator)); }
        Rational { if (denominator.signum() == 0) throw new IllegalArgumentException("Dzielenie przez zero"); BigInteger gcd = numerator.gcd(denominator); numerator = numerator.divide(gcd); denominator = denominator.divide(gcd); }
        @Override public int compareTo(Rational other) { return numerator.multiply(other.denominator).compareTo(other.numerator.multiply(denominator)); }
        @Override public String toString() { return denominator.equals(BigInteger.ONE) ? numerator.toString() : numerator + "/" + denominator; }
    }
}
