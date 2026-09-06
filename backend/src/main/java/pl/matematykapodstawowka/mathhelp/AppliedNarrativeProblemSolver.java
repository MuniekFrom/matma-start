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

/** Praktyczne zadania tekstowe z pieniędzmi, czasem, procentami, średnią i ułamkami. */
final class AppliedNarrativeProblemSolver {
    private static final String N = "-?\\d+(?:[.,]\\d+)?";
    private static final Pattern NUMBER = Pattern.compile(N);
    private static final Pattern MONEY_CHANGE = Pattern.compile(
            "(?:płaci\\p{L}*|zapłacono|daje|dano)[^\\d]*(\\d+)\\s*zł(?:\\s*(\\d+)\\s*gr)?.*?(?:kosztuj\\p{L}*|cena|zakup\\p{L}*)[^\\d]*(\\d+)\\s*zł(?:\\s*(\\d+)\\s*gr)?.*?reszt\\p{L}*");
    private static final Pattern MONEY_SUM = Pattern.compile(
            "(\\d+)\\s*zł\\s*(\\d+)\\s*gr\\s*(?:\\+|i|oraz)\\s*(\\d+)\\s*zł\\s*(\\d+)\\s*gr");
    private static final Pattern TIME_BETWEEN = Pattern.compile(
            "(?:od|zacz\\p{L}*\\s+(?:się\\s+)?o)\\s*([01]?\\d|2[0-3])[:.]([0-5]\\d).*?(?:do|skończ\\p{L}*\\s+(?:się\\s+)?o)\\s*([01]?\\d|2[0-3])[:.]([0-5]\\d)");
    private static final Pattern PROPORTIONAL_SPLIT = Pattern.compile(
            "podziel\\p{L}*\\s+(" + N + ")\\s*(zł|cm|m|kg|g)?\\s+w\\s+stosunku\\s+(\\d+)\\s*:\\s*(\\d+)(?:\\s*:\\s*(\\d+))?");
    private static final Pattern ORIGINAL_AFTER_CHANGE = Pattern.compile(
            "po\\s+(podwyżce|obniżce)\\s+o\\s+(" + N + ")\\s*%.*?(?:wynosi|kosztuje|to)\\s*(" + N + ")\\s*(zł|cm|kg)?");
    private static final Pattern SEQUENTIAL_CHANGES = Pattern.compile(
            "(?:cena|kwota|wartość)[^\\d]*(" + N + ")\\s*(zł|cm|kg)?.*?(obniż\\p{L}*|podwyż\\p{L}*|wzros\\p{L}*|spad\\p{L}*)[^\\d]*(" + N + ")\\s*%.*?(?:potem|następnie|później|a\\s+potem|a\\s+następnie).*?(obniż\\p{L}*|podwyż\\p{L}*|wzros\\p{L}*|spad\\p{L}*)[^\\d]*(" + N + ")\\s*%");
    private static final Pattern RELATIVE_CHANGE = Pattern.compile(
            "(?:wartość|cena|liczba|wynik|frekwencja).*?(wzros\\p{L}*|spad\\p{L}*|zmienił\\p{L}*|zmieniła\\p{L}*)\\s+z\\s+(" + N + ")\\s*(?:zł|%|cm|kg)?\\s+do\\s+(" + N + ")");
    private static final Pattern AVERAGE_HEADER = Pattern.compile(
            "średni\\p{L}*(?:\\s+arytmetyczn\\p{L}*)?\\s+(\\d+|dwóch|trzech|czterech|pięciu|sześciu|siedmiu|ośmiu|dziewięciu|dziesięciu)\\s+(?:liczb|wynik\\p{L}*|ocen\\p{L}*).*?(?:wynosi|to)\\s*(" + N + ")");
    private static final Pattern FRACTION = Pattern.compile("(\\d+)\\s*/\\s*(\\d+)");
    private static final Pattern FRACTION_OF_QUANTITY = Pattern.compile(
            "(?:było|miał\\p{L}*|znajdowało\\s+się)[^\\d]*(" + N + ")\\s*([a-ząćęłńóśźż]+)?.*?(?:zużyto|wydano|sprzedano|przeczytano|ubyło)[^\\d]*(\\d+)\\s*/\\s*(\\d+)");
    private static final Pattern WHOLE_AND_TWO_PARTS = Pattern.compile(
            "(?:ma|miał\\p{L}*|liczy|liczył\\p{L}*|zawiera|zawierał\\p{L}*|wynosi|wynosił\\p{L}*|był\\p{L}*)[^\\d]{0,30}(\\d+)\\s*(stron\\p{L}*|str\\.?|km|m|cm|kg|g|l|zł|element\\p{L}*|zadań|punkt\\p{L}*).*?"
                    + "(?:pierwsz\\p{L}*|najpierw|na\\s+początku)[^\\d]{0,35}(\\d+).*?(?:drugi\\p{L}*|następnie|potem|później)[^\\d]{0,35}(\\d+)");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = money(raw, text);
        if (result != null) return result;
        result = elapsedTime(raw, text);
        if (result != null) return result;
        result = proportionalSplit(raw, text);
        if (result != null) return result;
        result = percentageChanges(raw, text);
        if (result != null) return result;
        result = averages(raw, text);
        if (result != null) return result;
        return fractionsRemaining(raw, text);
    }

    private MathHelpSolution money(String raw, String text) {
        Matcher matcher = MONEY_CHANGE.matcher(text);
        if (matcher.find()) {
            int paid = cents(matcher.group(1), matcher.group(2));
            int cost = cents(matcher.group(3), matcher.group(4));
            if (paid < cost) return null;
            int change = paid - cost;
            return solution(raw, "PIENIĄDZE", "Reszta w złotych i groszach", List.of(
                    "Zamieniam obie kwoty na grosze: " + paid + " gr i " + cost + " gr.",
                    "Odejmuję cenę od wpłaconej kwoty: " + paid + " − " + cost + " = " + change + " gr.",
                    "Po zamianie otrzymuję " + money(change) + "."
            ), money(change), "Płacisz 20 zł za zakupy kosztujące 13 zł 40 gr. Ile otrzymasz reszty?");
        }
        matcher = MONEY_SUM.matcher(text);
        if (matcher.find() && containsAny(text, "+", "razem", "łącznie", "suma", "dodaj")) {
            int first = cents(matcher.group(1), matcher.group(2));
            int second = cents(matcher.group(3), matcher.group(4));
            int result = first + second;
            return solution(raw, "PIENIĄDZE", "Dodawanie złotych i groszy", List.of(
                    "Pierwsza kwota to " + first + " gr, a druga " + second + " gr.",
                    "Dodaję: " + first + " + " + second + " = " + result + " gr.",
                    "W złotych i groszach jest to " + money(result) + "."
            ), money(result), "Oblicz 4 zł 70 gr + 2 zł 80 gr.");
        }
        return null;
    }

    private MathHelpSolution elapsedTime(String raw, String text) {
        if (!containsAny(text, "ile czasu", "jak długo", "ile trwał", "ile trwała", "ile minęło")) return null;
        Matcher matcher = TIME_BETWEEN.matcher(text);
        if (!matcher.find()) return null;
        LocalTime start = LocalTime.of(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)));
        LocalTime end = LocalTime.of(Integer.parseInt(matcher.group(3)), Integer.parseInt(matcher.group(4)));
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < 0) minutes += 24 * 60;
        long hoursPart = minutes / 60, minutesPart = minutes % 60;
        String answer = duration(hoursPart, minutesPart);
        return solution(raw, "CZAS", "Czas trwania od godziny do godziny", List.of(
                "Zapisuję początek: " + clock(start) + " i koniec: " + clock(end) + ".",
                "Od początku do końca mija łącznie " + minutes + " minut.",
                "To " + answer + "."
        ), answer, "Zajęcia trwały od 08:35 do 10:05. Ile czasu trwały?");
    }

    private MathHelpSolution proportionalSplit(String raw, String text) {
        Matcher matcher = PROPORTIONAL_SPLIT.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal total = decimal(matcher.group(1));
        String unit = matcher.group(2) == null ? "" : " " + matcher.group(2);
        List<Integer> ratios = new ArrayList<>();
        ratios.add(Integer.parseInt(matcher.group(3)));
        ratios.add(Integer.parseInt(matcher.group(4)));
        if (matcher.group(5) != null) ratios.add(Integer.parseInt(matcher.group(5)));
        int ratioSum = ratios.stream().mapToInt(Integer::intValue).sum();
        if (ratioSum == 0) return null;
        BigDecimal onePart = total.divide(BigDecimal.valueOf(ratioSum), 12, RoundingMode.HALF_UP);
        List<BigDecimal> parts = ratios.stream().map(value -> onePart.multiply(BigDecimal.valueOf(value))).toList();
        BigDecimal result = null;
        if (text.contains("mniejsz")) result = parts.stream().min(BigDecimal::compareTo).orElse(null);
        else if (text.contains("większ")) result = parts.stream().max(BigDecimal::compareTo).orElse(null);
        else if (text.contains("pierwsz")) result = parts.get(0);
        else if (text.contains("drug")) result = parts.get(1);
        else if (text.contains("trzeci") && parts.size() == 3) result = parts.get(2);
        String answer = result == null ? join(parts, unit) : format(result) + unit;
        return solution(raw, "PROPORCJE", "Podział proporcjonalny", List.of(
                "Dodaję liczby w stosunku: " + ratios.stream().map(String::valueOf).reduce((a, b) -> a + " + " + b).orElse("") + " = " + ratioSum + ".",
                "Jedna część ma wartość " + format(total) + " ÷ " + ratioSum + " = " + format(onePart) + unit + ".",
                "Po pomnożeniu przez składniki stosunku otrzymuję: " + join(parts, unit) + "."
        ), answer, "Podziel 560 zł w stosunku 3:5. Podaj mniejszą część.");
    }

    private MathHelpSolution percentageChanges(String raw, String text) {
        Matcher matcher = ORIGINAL_AFTER_CHANGE.matcher(text);
        if (matcher.find() && containsAny(text, "wcześniej", "początkow", "przed zmian", "przed podwyż", "przed obniż")) {
            BigDecimal percent = decimal(matcher.group(2));
            BigDecimal finalValue = decimal(matcher.group(3));
            boolean increase = matcher.group(1).equals("podwyżce");
            BigDecimal factor = increase ? BigDecimal.ONE.add(percent.movePointLeft(2)) : BigDecimal.ONE.subtract(percent.movePointLeft(2));
            if (factor.signum() <= 0) return null;
            BigDecimal initial = finalValue.divide(factor, 12, RoundingMode.HALF_UP);
            String unit = matcher.group(4) == null ? "" : " " + matcher.group(4);
            return solution(raw, "PROCENTY W ZADANIACH", "Wartość przed zmianą procentową", List.of(
                    "Zmiana o " + format(percent) + "% daje mnożnik " + format(factor) + ".",
                    "Wartość końcowa jest równa wartości początkowej pomnożonej przez ten mnożnik.",
                    format(finalValue) + " ÷ " + format(factor) + " = " + format(initial) + unit + "."
            ), format(initial) + unit, "Po podwyżce o 20% cena wynosi 600 zł. Jaka była wcześniej?");
        }
        matcher = SEQUENTIAL_CHANGES.matcher(text);
        if (matcher.find() && containsAny(text, "ile wynosi", "ile kosztuje", "jaka jest", "oblicz", "wynosi teraz")) {
            BigDecimal initial = decimal(matcher.group(1));
            String unit = matcher.group(2) == null ? "" : " " + matcher.group(2);
            BigDecimal firstPercent = decimal(matcher.group(4)), secondPercent = decimal(matcher.group(6));
            BigDecimal firstFactor = changeFactor(matcher.group(3), firstPercent);
            BigDecimal secondFactor = changeFactor(matcher.group(5), secondPercent);
            BigDecimal afterFirst = initial.multiply(firstFactor);
            BigDecimal result = afterFirst.multiply(secondFactor);
            return solution(raw, "PROCENTY W ZADANIACH", "Dwie kolejne zmiany procentowe", List.of(
                    "Pierwszą zmianę zapisuję mnożnikiem " + format(firstFactor) + ": " + format(initial) + " · " + format(firstFactor) + " = " + format(afterFirst) + ".",
                    "Druga zmiana dotyczy już nowej wartości, a jej mnożnik to " + format(secondFactor) + ".",
                    format(afterFirst) + " · " + format(secondFactor) + " = " + format(result) + unit + "."
            ), format(result) + unit, "Cena 200 zł została obniżona o 10%, a potem podwyższona o 20%. Ile wynosi teraz?");
        }
        matcher = RELATIVE_CHANGE.matcher(text);
        if (matcher.find() && containsAny(text, "o ile procent", "jaki procent", "procentowa zmiana")) {
            BigDecimal from = decimal(matcher.group(2)), to = decimal(matcher.group(3));
            if (from.signum() == 0) return null;
            BigDecimal difference = to.subtract(from);
            BigDecimal percent = difference.abs().multiply(BigDecimal.valueOf(100)).divide(from.abs(), 12, RoundingMode.HALF_UP);
            String kind = difference.signum() >= 0 ? "wzrost" : "spadek";
            return solution(raw, "PROCENTY W ZADANIACH", "Procentowa zmiana wartości", List.of(
                    "Najpierw obliczam zmianę: |" + format(to) + " − " + format(from) + "| = " + format(difference.abs()) + ".",
                    "Zmianę odnoszę do wartości początkowej " + format(from) + ".",
                    format(difference.abs()) + " ÷ " + format(from.abs()) + " · 100% = " + format(percent) + "% — jest to " + kind + "."
            ), format(percent) + "%", "Wartość wzrosła z 120 do 150. O ile procent?");
        }
        return null;
    }

    private MathHelpSolution averages(String raw, String text) {
        Matcher header = AVERAGE_HEADER.matcher(text);
        if (!header.find()) return null;
        int count = count(header.group(1));
        BigDecimal average = decimal(header.group(2));
        BigDecimal requiredSum = average.multiply(BigDecimal.valueOf(count));
        List<BigDecimal> values = numbers(beforeOptions(text));
        if (containsAny(text, "jaka jest ich suma", "jaka suma", "oblicz sumę", "ile wynosi suma") && values.size() <= 2) {
            return solution(raw, "STATYSTYKA", "Suma przy znanej średniej", List.of(
                    "Średnia to suma podzielona przez liczbę wyników.",
                    "Dlatego sumę obliczam: średnia · liczba wyników.",
                    format(average) + " · " + count + " = " + format(requiredSum) + "."
            ), format(requiredSum), "Średnia pięciu liczb wynosi 14. Jaka jest ich suma?");
        }
        if (containsAny(text, "brakując", "ostatni", "czwart", "piąt", "szóst") && values.size() == count + 1) {
            List<BigDecimal> known = values.subList(2, values.size());
            BigDecimal knownSum = known.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal missing = requiredSum.subtract(knownSum);
            return solution(raw, "STATYSTYKA", "Brakująca wartość przy znanej średniej", List.of(
                    "Wymagana suma wszystkich " + count + " liczb to " + format(average) + " · " + count + " = " + format(requiredSum) + ".",
                    "Suma podanych liczb wynosi " + format(knownSum) + ".",
                    "Brakująca liczba: " + format(requiredSum) + " − " + format(knownSum) + " = " + format(missing) + "."
            ), format(missing), "Średnia 4 liczb wynosi 12. Trzy z nich to 8, 11 i 15. Oblicz czwartą.");
        }
        return null;
    }

    private MathHelpSolution fractionsRemaining(String raw, String text) {
        if (!containsAny(text, "został", "pozostał", "zostało", "pozostało", "jaka część", "jaką część", "jaki ułamek", "jakim ułamkiem")) return null;
        MathHelpSolution remainingPart = remainingAsFractionOfWhole(raw, text);
        if (remainingPart != null) return remainingPart;
        Matcher quantityMatcher = FRACTION_OF_QUANTITY.matcher(text);
        if (quantityMatcher.find()) {
            BigDecimal total = decimal(quantityMatcher.group(1));
            BigDecimal numerator = decimal(quantityMatcher.group(3)), denominator = decimal(quantityMatcher.group(4));
            if (denominator.signum() == 0) return null;
            BigDecimal used = total.multiply(numerator).divide(denominator, 12, RoundingMode.HALF_UP);
            BigDecimal result = total.subtract(used);
            String unit = quantityMatcher.group(2) == null ? "" : " " + quantityMatcher.group(2);
            return solution(raw, "UŁAMKI W ZADANIACH", "Pozostała część wielkości", List.of(
                    "Obliczam zużytą część: " + format(total) + " · " + format(numerator) + "/" + format(denominator) + " = " + format(used) + unit + ".",
                    "Odejmuję ją od całości.",
                    format(total) + " − " + format(used) + " = " + format(result) + unit + "."
            ), format(result) + unit, "W zbiorniku było 120 l wody. Zużyto 1/4. Ile zostało?");
        }
        Matcher matcher = FRACTION.matcher(text);
        List<Fraction> fractions = new ArrayList<>();
        while (matcher.find()) fractions.add(new Fraction(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2))));
        if (fractions.isEmpty() || fractions.size() > 3) return null;
        Fraction used = new Fraction(0, 1);
        for (Fraction fraction : fractions) used = used.add(fraction);
        Fraction remaining = new Fraction(1, 1).subtract(used);
        if (remaining.numerator.signum() < 0) return null;
        return solution(raw, "UŁAMKI W ZADANIACH", "Jaka część całości pozostała", List.of(
                "Całość zapisuję jako 1.",
                "Dodaję wykorzystane części: " + fractions.stream().map(Fraction::toString).reduce((a, b) -> a + " + " + b).orElse("") + " = " + used + ".",
                "Pozostało 1 − " + used + " = " + remaining + "."
        ), remaining.toString(), "Przeczytano 2/5 książki, a potem 1/5. Jaka część została?");
    }

    private MathHelpSolution remainingAsFractionOfWhole(String raw, String text) {
        if (!containsAny(text, "jaka część", "jaką część", "jaki ułamek", "jakim ułamkiem")) return null;
        Matcher matcher = WHOLE_AND_TWO_PARTS.matcher(beforeOptions(text));
        if (!matcher.find()) return null;

        BigInteger total = new BigInteger(matcher.group(1));
        BigInteger first = new BigInteger(matcher.group(3));
        BigInteger second = new BigInteger(matcher.group(4));
        BigInteger remaining = total.subtract(first).subtract(second);
        if (total.signum() <= 0 || first.signum() < 0 || second.signum() < 0 || remaining.signum() < 0) return null;

        Fraction rawFraction = new Fraction(remaining, total);
        BigInteger divisor = remaining.gcd(total);
        String unit = matcher.group(2);
        return solution(raw, "UŁAMKI W ZADANIACH", "Brakująca część całości", List.of(
                "Całość ma " + total + " " + unit + ". W dwóch pierwszych etapach wykorzystano " + first + " i " + second + " " + unit + ".",
                "Brakująca liczba: " + total + " − " + first + " − " + second + " = " + remaining + " " + unit + ".",
                "Zapisuję ją jako część całości: " + remaining + "/" + total + ".",
                "Skracam licznik i mianownik przez " + divisor + ": " + remaining + "/" + total + " = " + rawFraction + ". Sprawdzenie: " + first + " + " + second + " + " + remaining + " = " + total + "."
        ), rawFraction.toString(), "Książka ma 90 stron. Pierwszego dnia przeczytano 30 stron, a drugiego 24. Jaką część książki przeczytano trzeciego dnia?");
    }
    private static BigDecimal changeFactor(String word, BigDecimal percent) { return isIncrease(word) ? BigDecimal.ONE.add(percent.movePointLeft(2)) : BigDecimal.ONE.subtract(percent.movePointLeft(2)); }
    private static boolean isIncrease(String word) { return word.startsWith("podwyż") || word.startsWith("wzros"); }
    private static int cents(String zł, String gr) { return Integer.parseInt(zł) * 100 + (gr == null ? 0 : Integer.parseInt(gr)); }
    private static String money(int cents) { return (cents / 100) + " zł " + String.format(Locale.ROOT, "%02d", cents % 100) + " gr"; }
    private static String duration(long hours, long minutes) { if (hours == 0) return minutes + " min"; if (minutes == 0) return hours + " godz."; return hours + " godz. " + minutes + " min"; }
    private static String clock(LocalTime value) { return String.format(Locale.ROOT, "%02d:%02d", value.getHour(), value.getMinute()); }
    private static String join(List<BigDecimal> values, String unit) { return values.stream().map(value -> format(value) + unit).reduce((a, b) -> a + " i " + b).orElse(""); }
    private static int count(String value) { return switch (value) { case "dwóch" -> 2; case "trzech" -> 3; case "czterech" -> 4; case "pięciu" -> 5; case "sześciu" -> 6; case "siedmiu" -> 7; case "ośmiu" -> 8; case "dziewięciu" -> 9; case "dziesięciu" -> 10; default -> Integer.parseInt(value); }; }
    private static List<BigDecimal> numbers(String text) { Matcher matcher = NUMBER.matcher(text); List<BigDecimal> values = new ArrayList<>(); while (matcher.find()) values.add(decimal(matcher.group())); return values; }
    private static String beforeOptions(String text) { Matcher matcher = Pattern.compile("(?:^|\\s)[a-d]\\)\\s*").matcher(text); return matcher.find() ? text.substring(0, matcher.start()) : text; }
    private static boolean containsAny(String text, String... values) { for (String value : values) if (text.contains(value)) return true; return false; }
    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String normalize(String value) { return value.toLowerCase(Locale.ROOT).replace('−', '-').replaceAll("\\s+", " ").trim(); }
    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) { return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true); }

    private record Fraction(BigInteger numerator, BigInteger denominator) {
        Fraction(int numerator, int denominator) { this(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator)); }
        Fraction {
            if (denominator.signum() == 0) throw new IllegalArgumentException("Mianownik nie może być zerem");
            if (denominator.signum() < 0) { numerator = numerator.negate(); denominator = denominator.negate(); }
            BigInteger gcd = numerator.gcd(denominator); numerator = numerator.divide(gcd); denominator = denominator.divide(gcd);
        }
        Fraction add(Fraction other) { return new Fraction(numerator.multiply(other.denominator).add(other.numerator.multiply(denominator)), denominator.multiply(other.denominator)); }
        Fraction subtract(Fraction other) { return new Fraction(numerator.multiply(other.denominator).subtract(other.numerator.multiply(denominator)), denominator.multiply(other.denominator)); }
        @Override public String toString() { return denominator.equals(BigInteger.ONE) ? numerator.toString() : numerator + "/" + denominator; }
    }
}
