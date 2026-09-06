package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Geometria, algebra, proporcje, finanse i prawdopodobieństwo dla klas 4-8. */
final class AdvancedAppliedRuleSolver {
    private static final String N = "-?\\d+(?:[.,]\\d+)?";
    private static final Pattern LINEAR_BOTH = Pattern.compile("(" + N + ")?\\s*\\*?x\\s*([+-])\\s*(" + N + ")\\s*=\\s*(" + N + ")?\\s*\\*?x\\s*([+-])\\s*(" + N + ")");
    private static final Pattern PROPORTION = Pattern.compile("(" + N + ")\\s*/\\s*(" + N + ")\\s*=\\s*(?:x\\s*/\\s*(" + N + ")|(" + N + ")\\s*/\\s*x)");
    private static final Pattern SCALE = Pattern.compile("skali\\s+1\\s*:\\s*(\\d+).*?(" + N + ")\\s*(mm|cm|m).*?(?:rzeczywist|naprawdę|terenie)");
    private static final Pattern VAT = Pattern.compile("(?:cena\\s+netto|netto)[^\\d]*(" + N + ")\\s*zł.*?vat[^\\d]*(" + N + ")\\s*%");
    private static final Pattern SIMPLE_INTEREST = Pattern.compile("(?:kapitał|wpłacono|lokata)[^\\d]*(" + N + ")\\s*zł.*?(" + N + ")\\s*%.*?(\\d+)\\s*(?:lat|lata|rok|roku)");
    private static final Pattern BAG_PROBABILITY = Pattern.compile("(?:w\\s+(?:urnie|worku|pudełku))[^.?!]*?(\\d+)\\s+([\\p{L}-]+)[^\\d]+(\\d+)\\s+([\\p{L}-]+).*?prawdopodobieństwo.*?(?:wylosowania|wyciągnięcia)\\s+([\\p{L}-]+)");
    private static final Pattern OUTFITS = Pattern.compile("(\\d+)\\s+(?:koszul\\p{L}*|bluz\\p{L}*|gór\\p{L}*).*?(\\d+)\\s+(?:par\\p{L}*\\s+)?(?:spodni\\p{L}*|spódnic\\p{L}*|doł\\p{L}*).*?ile\\s+(?:stroj\\p{L}*|zestaw\\p{L}*|możliwości)");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = planeGeometry(raw, text);
        if (result != null) return result;
        result = angles(raw, text);
        if (result != null) return result;
        result = surfaceArea(raw, text);
        if (result != null) return result;
        result = equationsAndProportions(raw, text);
        if (result != null) return result;
        result = scale(raw, text);
        if (result != null) return result;
        result = finance(raw, text);
        if (result != null) return result;
        result = probability(raw, text);
        if (result != null) return result;
        return countingRule(raw, text);
    }

    private MathHelpSolution planeGeometry(String raw, String text) {
        List<BigDecimal> values = numbers(beforeOptions(text));
        if (containsAny(text, "pole trójkąta", "trójkąt") && text.contains("pole") && containsAny(text, "wysokość", "wysokości") && values.size() == 2) {
            BigDecimal base = values.get(0).abs(), height = values.get(1).abs();
            BigDecimal area = base.multiply(height).divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP);
            return formula(raw, "POLA FIGUR", "Pole trójkąta", "P = a · h ÷ 2", base + " · " + height + " ÷ 2", area, "jednostek²");
        }
        if (containsAny(text, "równoległobok", "romb") && text.contains("pole") && values.size() == 2) {
            BigDecimal area = values.get(0).abs().multiply(values.get(1).abs());
            return formula(raw, "POLA FIGUR", "Pole równoległoboku lub rombu", "P = a · h", values.get(0).abs() + " · " + values.get(1).abs(), area, "jednostek²");
        }
        if (text.contains("trapez") && text.contains("pole") && values.size() == 3) {
            BigDecimal a = values.get(0).abs(), b = values.get(1).abs(), h = values.get(2).abs();
            BigDecimal area = a.add(b).multiply(h).divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP);
            return formula(raw, "POLA FIGUR", "Pole trapezu", "P = (a + b) · h ÷ 2", "(" + a + " + " + b + ") · " + h + " ÷ 2", area, "jednostek²");
        }
        if (text.contains("obwód") && text.contains("trójkąt") && values.size() == 3) {
            BigDecimal perimeter = values.stream().map(BigDecimal::abs).reduce(BigDecimal.ZERO, BigDecimal::add);
            return solution(raw, "GEOMETRIA", "Obwód trójkąta", List.of(
                    "Obwód jest sumą długości wszystkich boków.",
                    join(values, " + ") + " = " + format(perimeter) + ".",
                    "Obwód wynosi " + format(perimeter) + " jednostek."
            ), format(perimeter), "Oblicz obwód trójkąta o bokach 5, 7 i 8 cm.");
        }
        if (text.contains("przekątn") && text.contains("kwadrat") && values.size() == 1) {
            BigDecimal side = values.get(0).abs();
            String answer = format(side) + "√2";
            return solution(raw, "TWIERDZENIE PITAGORASA", "Przekątna kwadratu", List.of(
                    "Przekątna dzieli kwadrat na trójkąt prostokątny o przyprostokątnych a i a.",
                    "d² = a² + a² = 2a².",
                    "d = a√2 = " + answer + "."
            ), answer, "Oblicz przekątną kwadratu o boku 7 cm.");
        }
        if (text.contains("wysokość") && text.contains("trójką") && text.contains("równoboczn") && values.size() == 1) {
            BigDecimal side = values.get(0).abs();
            String coefficient = format(side.divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP));
            String answer = coefficient + "√3";
            return solution(raw, "TWIERDZENIE PITAGORASA", "Wysokość trójkąta równobocznego", List.of(
                    "Wysokość dzieli trójkąt równoboczny na dwa trójkąty 30°–60°–90°.",
                    "Korzystam ze wzoru h = a√3 ÷ 2.",
                    "h = " + format(side) + "√3 ÷ 2 = " + answer + "."
            ), answer, "Oblicz wysokość trójkąta równobocznego o boku 8 cm.");
        }
        return null;
    }

    private MathHelpSolution angles(String raw, String text) {
        List<BigDecimal> values = numbers(beforeOptions(text));
        if (!containsAny(text, "kąt", "kąty", "miarę") || !containsAny(text, "brakując", "trzeci", "czwarty", "oblicz")) return null;
        BigDecimal full;
        String figure;
        if (text.contains("trójką") && values.size() == 2) { full = BigDecimal.valueOf(180); figure = "trójkąta"; }
        else if (text.contains("czworoką") && values.size() == 3) { full = BigDecimal.valueOf(360); figure = "czworokąta"; }
        else return null;
        BigDecimal known = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal missing = full.subtract(known);
        if (missing.signum() <= 0) return null;
        return solution(raw, "KĄTY", "Brakujący kąt " + figure, List.of(
                "Suma kątów " + figure + " wynosi " + format(full) + "°.",
                "Suma podanych kątów: " + join(values, " + ") + " = " + format(known) + "°.",
                "Brakujący kąt: " + format(full) + "° − " + format(known) + "° = " + format(missing) + "°."
        ), format(missing) + "°", "W trójkącie dwa kąty mają 45° i 65°. Oblicz trzeci kąt.");
    }

    private MathHelpSolution surfaceArea(String raw, String text) {
        if (!containsAny(text, "pole powierzchni", "powierzchnię całkowitą")) return null;
        List<BigDecimal> v = numbers(beforeOptions(text));
        if (text.contains("sześcian") && v.size() == 1) {
            BigDecimal a = v.get(0).abs(), area = a.multiply(a).multiply(BigDecimal.valueOf(6));
            return formula(raw, "FIGURY PRZESTRZENNE", "Pole powierzchni sześcianu", "Pc = 6a²", "6 · " + a + "²", area, "jednostek²");
        }
        if (text.contains("prostopadłościan") && v.size() == 3) {
            BigDecimal a = v.get(0).abs(), b = v.get(1).abs(), c = v.get(2).abs();
            BigDecimal area = a.multiply(b).add(a.multiply(c)).add(b.multiply(c)).multiply(BigDecimal.valueOf(2));
            return formula(raw, "FIGURY PRZESTRZENNE", "Pole powierzchni prostopadłościanu", "Pc = 2(ab + ac + bc)", "2 · (" + a + "·" + b + " + " + a + "·" + c + " + " + b + "·" + c + ")", area, "jednostek²");
        }
        if (text.contains("graniastosłup") && v.size() == 3 && containsAny(text, "pole podstawy", "obwód podstawy", "wysokość")) {
            BigDecimal baseArea = v.get(0).abs(), basePerimeter = v.get(1).abs(), height = v.get(2).abs();
            BigDecimal area = baseArea.multiply(BigDecimal.valueOf(2)).add(basePerimeter.multiply(height));
            return formula(raw, "FIGURY PRZESTRZENNE", "Pole powierzchni graniastosłupa", "Pc = 2Pp + Ob · H", "2·" + baseArea + " + " + basePerimeter + "·" + height, area, "jednostek²");
        }
        return null;
    }

    private MathHelpSolution equationsAndProportions(String raw, String text) {
        Matcher m = LINEAR_BOTH.matcher(text.replace(" ", ""));
        if (m.find()) {
            BigDecimal a = coefficient(m.group(1)), b = signed(m.group(2), m.group(3));
            BigDecimal c = coefficient(m.group(4)), d = signed(m.group(5), m.group(6));
            BigDecimal xCoefficient = a.subtract(c), constant = d.subtract(b);
            if (xCoefficient.signum() == 0) return null;
            BigDecimal x = constant.divide(xCoefficient, 12, RoundingMode.HALF_UP).stripTrailingZeros();
            return solution(raw, "RÓWNANIA", "Równanie z niewiadomą po obu stronach", List.of(
                    "Przenoszę wyrazy z x na lewą stronę, a liczby na prawą.",
                    "(" + format(a) + " − " + format(c) + ")x = " + format(d) + " − " + format(b) + ", czyli " + format(xCoefficient) + "x = " + format(constant) + ".",
                    "Dzielę przez " + format(xCoefficient) + " i otrzymuję x = " + format(x) + "."
            ), "x = " + format(x), "Rozwiąż równanie 5x + 3 = 2x + 18.");
        }
        m = PROPORTION.matcher(text.replace(" ", ""));
        if (m.find() && containsAny(text, "proporcj", "oblicz x", "wyznacz x", "rozwiąż")) {
            BigDecimal a = decimal(m.group(1)), b = decimal(m.group(2));
            if (a.signum() == 0 || b.signum() == 0) return null;
            BigDecimal x;
            String cross;
            if (m.group(3) != null) { BigDecimal d = decimal(m.group(3)); x = a.multiply(d).divide(b, 12, RoundingMode.HALF_UP); cross = format(b) + "x = " + format(a) + " · " + format(d); }
            else { BigDecimal c = decimal(m.group(4)); x = b.multiply(c).divide(a, 12, RoundingMode.HALF_UP); cross = format(a) + "x = " + format(b) + " · " + format(c); }
            return solution(raw, "PROPORCJE", "Rozwiązywanie proporcji", List.of(
                    "Mnożę wyrazy proporcji na krzyż.",
                    cross + ".",
                    "Po podzieleniu otrzymuję x = " + format(x) + "."
            ), "x = " + format(x), "Rozwiąż proporcję 3/5 = x/20.");
        }
        return null;
    }

    private MathHelpSolution scale(String raw, String text) {
        Matcher m = SCALE.matcher(text);
        if (!m.find()) return null;
        BigDecimal denominator = decimal(m.group(1)), mapDistance = decimal(m.group(2));
        String unit = m.group(3);
        BigDecimal real = mapDistance.multiply(denominator);
        String answer;
        if (unit.equals("cm") && real.compareTo(BigDecimal.valueOf(100_000)) >= 0) answer = format(real.divide(BigDecimal.valueOf(100_000), 12, RoundingMode.HALF_UP)) + " km";
        else if (unit.equals("cm") && real.compareTo(BigDecimal.valueOf(100)) >= 0) answer = format(real.divide(BigDecimal.valueOf(100), 12, RoundingMode.HALF_UP)) + " m";
        else answer = format(real) + " " + unit;
        return solution(raw, "SKALA", "Odległość rzeczywista ze skali", List.of(
                "Skala 1:" + format(denominator) + " oznacza, że 1 jednostka na mapie odpowiada " + format(denominator) + " takim jednostkom w rzeczywistości.",
                "Mnożę: " + format(mapDistance) + " · " + format(denominator) + " = " + format(real) + " " + unit + ".",
                "Po wygodnej zamianie jednostek otrzymuję " + answer + "."
        ), answer, "Na mapie w skali 1:50000 odległość wynosi 4 cm. Ile to w terenie?");
    }

    private MathHelpSolution finance(String raw, String text) {
        Matcher m = VAT.matcher(text);
        if (m.find()) {
            BigDecimal net = decimal(m.group(1)), percent = decimal(m.group(2));
            BigDecimal tax = net.multiply(percent).divide(BigDecimal.valueOf(100), 12, RoundingMode.HALF_UP);
            BigDecimal gross = net.add(tax);
            return solution(raw, "PROCENTY I FINANSE", "Cena brutto z podatkiem VAT", List.of(
                    "Obliczam VAT: " + format(net) + " · " + format(percent) + "% = " + format(tax) + " zł.",
                    "Dodaję podatek do ceny netto.",
                    format(net) + " + " + format(tax) + " = " + format(gross) + " zł."
            ), format(gross) + " zł", "Cena netto to 200 zł, a VAT 23%. Oblicz cenę brutto.");
        }
        m = SIMPLE_INTEREST.matcher(text);
        if (m.find() && containsAny(text, "odset", "ile będzie", "wartość lokaty", "kapitaliz")) {
            BigDecimal capital = decimal(m.group(1)), rate = decimal(m.group(2)); int years = Integer.parseInt(m.group(3));
            BigDecimal factor = BigDecimal.ONE.add(rate.divide(BigDecimal.valueOf(100), 12, RoundingMode.HALF_UP));
            BigDecimal finalValue = capital.multiply(factor.pow(years)).setScale(2, RoundingMode.HALF_UP);
            return solution(raw, "PROCENTY I FINANSE", "Lokata z roczną kapitalizacją", List.of(
                    "Roczny mnożnik wynosi 1 + " + format(rate) + "% = " + format(factor) + ".",
                    "Przy rocznej kapitalizacji stosuję wzór K = K₀ · (1 + p)^n.",
                    format(capital) + " · " + format(factor) + "^" + years + " = " + format(finalValue) + " zł."
            ), format(finalValue) + " zł", "Wpłacono 1000 zł na 2 lata, 5% rocznie z kapitalizacją roczną. Ile będzie na koncie?");
        }
        return null;
    }

    private MathHelpSolution probability(String raw, String text) {
        if (text.contains("monet") && text.contains("prawdopodobieństwo")) {
            boolean twice = containsAny(text, "dwa razy", "dwukrotnie", "w dwóch rzutach");
            String answer = twice && containsAny(text, "dwa orły", "dwóch orłów") ? "1/4" : "1/2";
            return solution(raw, "PRAWDOPODOBIEŃSTWO", "Rzut monetą", List.of(
                    "W jednym rzucie są dwa jednakowo możliwe wyniki: orzeł i reszka.",
                    twice ? "Dla dwóch niezależnych rzutów mnożę prawdopodobieństwa." : "Jeden wskazany wynik jest korzystny z dwóch możliwych.",
                    "Prawdopodobieństwo wynosi " + answer + "."
            ), answer, "Jakie jest prawdopodobieństwo wyrzucenia dwóch orłów w dwóch rzutach monetą?");
        }
        if (text.contains("kostk") && text.contains("prawdopodobieństwo")) {
            int favorable;
            if (containsAny(text, "parzyst")) favorable = 3;
            else if (containsAny(text, "nieparzyst")) favorable = 3;
            else {
                Matcher number = Pattern.compile("(?:wyrzucenia|otrzymania)\\s+(\\d)").matcher(text);
                if (!number.find()) return null;
                favorable = Integer.parseInt(number.group(1)) >= 1 && Integer.parseInt(number.group(1)) <= 6 ? 1 : 0;
            }
            Fraction fraction = new Fraction(favorable, 6);
            return solution(raw, "PRAWDOPODOBIEŃSTWO", "Rzut kostką", List.of(
                    "Kostka ma 6 jednakowo możliwych wyników.",
                    "Liczba wyników sprzyjających to " + favorable + ".",
                    "P = " + favorable + "/6 = " + fraction + "."
            ), fraction.toString(), "Jakie jest prawdopodobieństwo wyrzucenia liczby parzystej na kostce?");
        }
        Matcher m = BAG_PROBABILITY.matcher(text);
        if (m.find()) {
            int first = Integer.parseInt(m.group(1)), second = Integer.parseInt(m.group(3)); String requested = m.group(5);
            int favorable = requested.startsWith(stem(m.group(2))) ? first : requested.startsWith(stem(m.group(4))) ? second : -1;
            if (favorable < 0 || first + second == 0) return null;
            Fraction fraction = new Fraction(favorable, first + second);
            return solution(raw, "PRAWDOPODOBIEŃSTWO", "Losowanie z urny", List.of(
                    "Wszystkich elementów jest " + first + " + " + second + " = " + (first + second) + ".",
                    "Wyników sprzyjających jest " + favorable + ".",
                    "P = " + favorable + "/" + (first + second) + " = " + fraction + "."
            ), fraction.toString(), "W urnie są 3 kule czerwone i 5 niebieskich. Oblicz prawdopodobieństwo czerwonej.");
        }
        return null;
    }

    private MathHelpSolution countingRule(String raw, String text) {
        Matcher m = OUTFITS.matcher(text);
        if (!m.find()) return null;
        int tops = Integer.parseInt(m.group(1)), bottoms = Integer.parseInt(m.group(2)), result = tops * bottoms;
        return solution(raw, "KOMBINATORYKA", "Reguła mnożenia", List.of(
                "Do każdej z " + tops + " górnych części można dobrać " + bottoms + " dolnych części.",
                "Liczbę możliwości obliczam przez mnożenie.",
                tops + " · " + bottoms + " = " + result + "."
        ), Integer.toString(result), "Są 4 koszulki i 3 pary spodni. Ile strojów można utworzyć?");
    }

    private MathHelpSolution formula(String raw, String topic, String title, String formula, String substitution, BigDecimal result, String unit) { return solution(raw, topic, title, List.of("Wybieram wzór: " + formula + ".", "Podstawiam: " + substitution + ".", "Otrzymuję " + format(result) + " " + unit + "."), format(result), "Ułóż podobne zadanie z innymi danymi."); }
    private static BigDecimal coefficient(String value) { return value == null || value.isBlank() ? BigDecimal.ONE : decimal(value); }
    private static BigDecimal signed(String sign, String value) { BigDecimal n = decimal(value); return sign.equals("-") ? n.negate() : n; }
    private static String stem(String word) { return word.substring(0, Math.min(4, word.length())); }
    private static List<BigDecimal> numbers(String text) { Matcher m = Pattern.compile("(?<![\\p{L}])" + N).matcher(text); List<BigDecimal> result = new ArrayList<>(); while (m.find()) result.add(decimal(m.group())); return result; }
    private static String beforeOptions(String text) { Matcher m = Pattern.compile("(?:^|\\s)[a-d]\\)\\s*").matcher(text); return m.find() ? text.substring(0, m.start()) : text; }
    private static String join(List<BigDecimal> values, String delimiter) { return values.stream().map(AdvancedAppliedRuleSolver::format).reduce((a, b) -> a + delimiter + b).orElse(""); }
    private static boolean containsAny(String text, String... values) { for (String value : values) if (text.contains(value)) return true; return false; }
    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String normalize(String value) { return value.toLowerCase(Locale.ROOT).replace('×', '*').replace('·', '*').replace('−', '-').replaceAll("\\s+", " ").trim(); }
    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) { return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true); }

    private record Fraction(BigInteger numerator, BigInteger denominator) {
        Fraction(int numerator, int denominator) { this(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator)); }
        Fraction { BigInteger gcd = numerator.gcd(denominator); numerator = numerator.divide(gcd); denominator = denominator.divide(gcd); }
        @Override public String toString() { return denominator.equals(BigInteger.ONE) ? numerator.toString() : numerator + "/" + denominator; }
    }
}
