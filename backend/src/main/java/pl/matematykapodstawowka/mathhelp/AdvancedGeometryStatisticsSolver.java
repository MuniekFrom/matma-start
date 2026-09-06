package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dalsze zadania tekstowe z geometrii, klasyfikacji figur i prawdopodobieństwa. */
final class AdvancedGeometryStatisticsSolver {
    private static final String N = "\\d+(?:[.,]\\d+)?";
    private static final Pattern ANGLE_TYPE = Pattern.compile("(?:określ|podaj|jaki).*?(?:rodzaj\\p{L}*\\s+)?(?<!\\p{L})kąt\\p{L}*[^\\d]*(" + N + ")\\s*°?");
    private static final Pattern RECT_AREA_SIDE = Pattern.compile("prostokąt\\p{L}*.*?pole[^\\d]*(" + N + ").*?(?:jeden\\s+bok|bok)[^\\d]*(" + N + ").*?(?:drugi\\s+bok|brakując\\p{L}*\\s+bok)");
    private static final Pattern RECT_PERIMETER_SIDE = Pattern.compile("prostokąt\\p{L}*.*?obwód[^\\d]*(" + N + ").*?(?:jeden\\s+bok|bok)[^\\d]*(" + N + ").*?(?:drugi\\s+bok|brakując\\p{L}*\\s+bok)");
    private static final Pattern SQUARE_AREA_SIDE = Pattern.compile("kwadrat\\p{L}*.*?pole[^\\d]*(" + N + ").*?(?:bok|długość\\s+boku)");
    private static final Pattern POLYGON_NUMBER = Pattern.compile("(\\d+)\\s*[- ]?kąt\\p{L}*");
    private static final Pattern PRISM = Pattern.compile("graniastosłup\\p{L}*\\s+(trójkątn\\p{L}*|czworokątn\\p{L}*|pięciokątn\\p{L}*|sześciokątn\\p{L}*|ośmiokątn\\p{L}*|\\d+[- ]?kątn\\p{L}*)");
    private static final Pattern TWO_DICE_SUM = Pattern.compile("(?:dwóch\\s+rzut\\p{L}*|dwiema\\s+kostk\\p{L}*|dwóch\\s+kostk\\p{L}*).*?sum\\p{L}*[^\\d]*(\\d+)|sum\\p{L}*[^\\d]*(\\d+).*?(?:dwóch\\s+rzut\\p{L}*|dwiema\\s+kostk\\p{L}*|dwóch\\s+kostk\\p{L}*)");
    private static final Pattern WITHOUT_REPLACEMENT = Pattern.compile("(?:urnie|worku|pudełku)[^\\d]*(\\d+)\\s+([\\p{L}-]+)[^\\d]+(\\d+)\\s+([\\p{L}-]+).*?(?:dwie|dwóch|2).*?([\\p{L}-]+).*?(?:bez\\s+zwracania|bez\\s+odkładania)");
    private static final Pattern FREQUENCY_PERCENT = Pattern.compile("(?:spośród|z)\\s+(\\d+)\\s+.{0,100}?(\\d+)\\s+.{0,100}?(?:jaki\\s+procent|ile\\s+procent)");
    private static final Pattern ANY_NUMBER = Pattern.compile(N);
    private static final Map<String, Integer> POLYGON_NAMES = polygonNames();

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = classification(raw, text);
        if (result != null) return result;
        result = missingGeometry(raw, text);
        if (result != null) return result;
        result = polygonsAndSolids(raw, text);
        if (result != null) return result;
        return probability(raw, text);
    }

    private MathHelpSolution classification(String raw, String text) {
        if (text.contains("trójką") && containsAny(text, "jaki to", "określ rodzaj", "sklasyfikuj")) {
            List<BigDecimal> values = numbers(text);
            if (values.size() != 3) return null;
            if (text.contains("bok")) return classifyBySides(raw, values);
            if (text.contains("kąt")) return classifyByAngles(raw, values);
        }
        Matcher matcher = ANGLE_TYPE.matcher(text);
        if (matcher.find()) {
            BigDecimal angle = decimal(matcher.group(1));
            String type;
            if (angle.signum() < 0 || angle.compareTo(BigDecimal.valueOf(360)) > 0) return null;
            if (angle.signum() == 0) type = "kąt zerowy";
            else if (angle.compareTo(BigDecimal.valueOf(90)) < 0) type = "kąt ostry";
            else if (angle.compareTo(BigDecimal.valueOf(90)) == 0) type = "kąt prosty";
            else if (angle.compareTo(BigDecimal.valueOf(180)) < 0) type = "kąt rozwarty";
            else if (angle.compareTo(BigDecimal.valueOf(180)) == 0) type = "kąt półpełny";
            else if (angle.compareTo(BigDecimal.valueOf(360)) < 0) type = "kąt wklęsły";
            else type = "kąt pełny";
            return solution(raw, "KĄTY", "Klasyfikowanie kąta", List.of(
                    "Porównuję miarę kąta z wartościami 90°, 180° i 360°.",
                    "Miara wynosi " + format(angle) + "°.",
                    "Jest to " + type + "."
            ), type, "Określ rodzaj kąta 135°.");
        }

        return null;
    }

    private MathHelpSolution classifyBySides(String raw, List<BigDecimal> sides) {
        List<BigDecimal> sorted = sides.stream().sorted().toList();
        if (sorted.get(0).signum() <= 0 || sorted.get(0).add(sorted.get(1)).compareTo(sorted.get(2)) <= 0) return null;
        String type = sorted.get(0).compareTo(sorted.get(2)) == 0 ? "trójkąt równoboczny"
                : sorted.get(0).compareTo(sorted.get(1)) == 0 || sorted.get(1).compareTo(sorted.get(2)) == 0 ? "trójkąt równoramienny"
                : "trójkąt różnoboczny";
        return solution(raw, "TRÓJKĄTY", "Klasyfikacja według boków", List.of(
                "Sprawdzam warunek trójkąta — suma dwóch krótszych boków jest większa od najdłuższego.",
                "Porównuję długości wszystkich trzech boków.",
                "Otrzymuję: " + type + "."
        ), type, "Określ rodzaj trójkąta o bokach 6, 6 i 9.");
    }

    private MathHelpSolution classifyByAngles(String raw, List<BigDecimal> angles) {
        BigDecimal sum = angles.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sum.compareTo(BigDecimal.valueOf(180)) != 0 || angles.stream().anyMatch(value -> value.signum() <= 0)) return null;
        BigDecimal largest = angles.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        String type = largest.compareTo(BigDecimal.valueOf(90)) < 0 ? "trójkąt ostrokątny"
                : largest.compareTo(BigDecimal.valueOf(90)) == 0 ? "trójkąt prostokątny" : "trójkąt rozwartokątny";
        return solution(raw, "TRÓJKĄTY", "Klasyfikacja według kątów", List.of(
                "Sprawdzam sumę kątów: wynosi 180°.",
                "Największy kąt ma " + format(largest) + "°.",
                "Otrzymuję: " + type + "."
        ), type, "Określ rodzaj trójkąta o kątach 40°, 60° i 80°.");
    }

    private MathHelpSolution missingGeometry(String raw, String text) {
        Matcher matcher = RECT_AREA_SIDE.matcher(text);
        if (matcher.find()) {
            BigDecimal area = decimal(matcher.group(1)), side = decimal(matcher.group(2));
            if (side.signum() <= 0) return null;
            BigDecimal result = area.divide(side, 10, RoundingMode.HALF_UP);
            return formula(raw, "PROSTOKĄT", "Brakujący bok z pola", "b = P ÷ a", area + " ÷ " + side, result);
        }
        matcher = RECT_PERIMETER_SIDE.matcher(text);
        if (matcher.find()) {
            BigDecimal perimeter = decimal(matcher.group(1)), side = decimal(matcher.group(2));
            BigDecimal result = perimeter.divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP).subtract(side);
            if (result.signum() <= 0) return null;
            return formula(raw, "PROSTOKĄT", "Brakujący bok z obwodu", "b = O ÷ 2 − a", perimeter + " ÷ 2 − " + side, result);
        }
        matcher = SQUARE_AREA_SIDE.matcher(text);
        if (matcher.find()) {
            BigDecimal area = decimal(matcher.group(1));
            int root = (int) Math.sqrt(area.doubleValue());
            if (BigDecimal.valueOf(root).pow(2).compareTo(area) != 0) return null;
            return formula(raw, "KWADRAT", "Bok kwadratu z pola", "a = √P", "√" + format(area), BigDecimal.valueOf(root));
        }
        return null;
    }

    private MathHelpSolution polygonsAndSolids(String raw, String text) {
        int sides = polygonSides(text);
        if (sides >= 3 && text.contains("sum") && text.contains("kąt") && text.contains("wewnętrz")) {
            int sum = (sides - 2) * 180;
            return solution(raw, "WIELOKĄTY", "Suma kątów wewnętrznych", List.of(
                    "Wielokąt ma " + sides + " boków.",
                    "Korzystam ze wzoru S = (n − 2) · 180°.",
                    "S = (" + sides + " − 2) · 180° = " + sum + "°."
            ), sum + "°", "Oblicz sumę kątów wewnętrznych ośmiokąta.");
        }
        if (sides >= 3 && text.contains("foremn") && containsAny(text, "jeden kąt", "kąt wewnętrzny", "miara kąta")) {
            BigDecimal angle = BigDecimal.valueOf((long) (sides - 2) * 180).divide(BigDecimal.valueOf(sides), 10, RoundingMode.HALF_UP);
            return solution(raw, "WIELOKĄTY FOREMNE", "Kąt wewnętrzny wielokąta foremnego", List.of(
                    "Suma kątów wynosi (" + sides + " − 2) · 180°.",
                    "W wielokącie foremnym wszystkie kąty są równe.",
                    "Dzielę sumę przez " + sides + " i otrzymuję " + format(angle) + "°."
            ), format(angle) + "°", "Oblicz kąt wewnętrzny sześciokąta foremnego.");
        }
        Matcher prism = PRISM.matcher(text);
        if (prism.find()) {
            int n = prismBaseSides(prism.group(1));
            if (n < 3) return null;
            String requested = text.contains("wierzchoł" ) ? "wierzchołków"
                    : text.contains("krawęd" ) ? "krawędzi" : text.contains("ścian" ) ? "ścian" : "";
            if (requested.isBlank()) return null;
            int answer = requested.startsWith("wierzchoł") ? 2 * n : requested.startsWith("krawęd") ? 3 * n : n + 2;
            String label = requested.startsWith("wierzchoł") ? "wierzchołków" : requested.startsWith("krawęd") ? "krawędzi" : "ścian";
            return solution(raw, "GRANIASTOSŁUPY", "Elementy graniastosłupa", List.of(
                    "Podstawa ma " + n + " boków.",
                    "Graniastosłup n-kątny ma 2n wierzchołków, 3n krawędzi i n+2 ściany.",
                    "Liczba " + label + " wynosi " + answer + "."
            ), Integer.toString(answer), "Ile krawędzi ma graniastosłup sześciokątny?");
        }
        if (text.contains("prostopadłościan") && containsAny(text, "ile ścian", "ile krawędzi", "ile wierzchołków")) {
            int answer = text.contains("ścian") ? 6 : text.contains("krawędzi") ? 12 : 8;
            return solution(raw, "BRYŁY", "Elementy prostopadłościanu", List.of(
                    "Prostopadłościan ma trzy pary przeciwległych ścian.",
                    "Ma 6 ścian, 12 krawędzi i 8 wierzchołków.",
                    "Szukana liczba wynosi " + answer + "."
            ), Integer.toString(answer), "Ile krawędzi ma prostopadłościan?");
        }
        return null;
    }

    private MathHelpSolution probability(String raw, String text) {
        Matcher frequency = FREQUENCY_PERCENT.matcher(text);
        if (frequency.find()) {
            BigDecimal total = decimal(frequency.group(1)), favorable = decimal(frequency.group(2));
            if (total.signum() <= 0 || favorable.compareTo(total) > 0) return null;
            BigDecimal percent = favorable.multiply(BigDecimal.valueOf(100)).divide(total, 10, RoundingMode.HALF_UP);
            return solution(raw, "STATYSTYKA I PROCENTY", "Częstość jako procent", List.of(
                    "Dzielę liczbę wskazanych przypadków przez liczbę wszystkich przypadków.",
                    format(favorable) + " ÷ " + format(total) + " · 100%.",
                    "Otrzymuję " + format(percent) + "%."
            ), format(percent) + "%", "Spośród 25 uczniów 10 wybrało rower. Jaki to procent?");
        }
        if (!text.contains("prawdopodobieństwo") && !containsAny(text, "jakie jest p", "oblicz p")) return null;
        Matcher matcher = TWO_DICE_SUM.matcher(text);
        if (matcher.find()) {
            int target = Integer.parseInt(matcher.group(1) != null ? matcher.group(1) : matcher.group(2));
            int favorable = 0;
            for (int first = 1; first <= 6; first++) for (int second = 1; second <= 6; second++) if (first + second == target) favorable++;
            Fraction result = new Fraction(favorable, 36);
            return solution(raw, "PRAWDOPODOBIEŃSTWO", "Suma oczek na dwóch kostkach", List.of(
                    "Dwie kostki dają 6 · 6 = 36 jednakowo możliwych uporządkowanych wyników.",
                    "Liczę pary, których suma wynosi " + target + ": jest ich " + favorable + ".",
                    "P = " + favorable + "/36 = " + result + "."
            ), result.toString(), "Oblicz prawdopodobieństwo sumy 8 w dwóch rzutach kostką.");
        }
        matcher = WITHOUT_REPLACEMENT.matcher(text);
        if (matcher.find()) {
            int first = Integer.parseInt(matcher.group(1)), second = Integer.parseInt(matcher.group(3));
            String requested = matcher.group(5);
            int favorable = requested.startsWith(stem(matcher.group(2))) ? first : requested.startsWith(stem(matcher.group(4))) ? second : -1;
            int total = first + second;
            if (favorable < 2 || total < 2) return null;
            Fraction result = new Fraction(favorable * (favorable - 1), total * (total - 1));
            return solution(raw, "PRAWDOPODOBIEŃSTWO", "Dwa losowania bez zwracania", List.of(
                    "W pierwszym losowaniu prawdopodobieństwo wynosi " + favorable + "/" + total + ".",
                    "Po wylosowaniu jednego takiego elementu zostaje " + (favorable - 1) + " z " + (total - 1) + ".",
                    "Mnożę: " + favorable + "/" + total + " · " + (favorable - 1) + "/" + (total - 1) + " = " + result + "."
            ), result.toString(), "W urnie są 4 czerwone i 3 niebieskie kule. Oblicz P dwóch czerwonych bez zwracania.");
        }
        matcher = FREQUENCY_PERCENT.matcher(text);
        if (matcher.find()) {
            BigDecimal total = decimal(matcher.group(1)), favorable = decimal(matcher.group(2));
            if (total.signum() <= 0 || favorable.compareTo(total) > 0) return null;
            BigDecimal percent = favorable.multiply(BigDecimal.valueOf(100)).divide(total, 10, RoundingMode.HALF_UP);
            return solution(raw, "STATYSTYKA I PROCENTY", "Częstość jako procent", List.of(
                    "Dzielę liczbę wskazanych przypadków przez liczbę wszystkich przypadków.",
                    format(favorable) + " ÷ " + format(total) + " · 100%.",
                    "Otrzymuję " + format(percent) + "%."
            ), format(percent) + "%", "Spośród 25 uczniów 10 wybrało rower. Jaki to procent?");
        }
        return null;
    }

    private MathHelpSolution formula(String raw, String topic, String title, String formula, String substitution, BigDecimal result) {
        return solution(raw, topic, title, List.of("Przekształcam właściwy wzór: " + formula + ".", "Podstawiam: " + substitution + ".", "Otrzymuję " + format(result) + "."), format(result), "Ułóż podobne zadanie z innymi danymi.");
    }

    private static int polygonSides(String text) {
        Matcher matcher = POLYGON_NUMBER.matcher(text);
        if (matcher.find()) return Integer.parseInt(matcher.group(1));
        String folded = fold(text);
        if (folded.contains("trojkat")) return 3;
        if (folded.contains("czworokat")) return 4;
        if (folded.contains("pieciokat")) return 5;
        if (folded.contains("szesciokat")) return 6;
        if (folded.contains("siedmiokat")) return 7;
        if (folded.contains("osmiokat")) return 8;
        if (folded.contains("dziewieciokat")) return 9;
        if (folded.contains("dziesieciokat")) return 10;
        return -1;
    }
    private static int prismBaseSides(String value) {
        Matcher matcher = Pattern.compile("(\\d+)").matcher(value);
        if (matcher.find()) return Integer.parseInt(matcher.group(1));
        String folded = fold(value);
        if (folded.startsWith("trojkatn")) return 3;
        if (folded.startsWith("czworokatn")) return 4;
        if (folded.startsWith("pieciokatn")) return 5;
        if (folded.startsWith("szesciokatn")) return 6;
        if (folded.startsWith("siedmiokatn")) return 7;
        if (folded.startsWith("osmiokatn")) return 8;
        return -1;
    }
    private static Map<String, Integer> polygonNames() {
        Map<String, Integer> result = new HashMap<>();
        result.put("trójkąta", 3); result.put("czworokąta", 4); result.put("pięciokąta", 5);
        result.put("sześciokąta", 6); result.put("siedmiokąta", 7); result.put("ośmiokąta", 8);
        result.put("dziewięciokąta", 9); result.put("dziesięciokąta", 10);
        return result;
    }

    private static List<BigDecimal> numbers(String text) { Matcher matcher = ANY_NUMBER.matcher(text); List<BigDecimal> values = new ArrayList<>(); while (matcher.find()) values.add(decimal(matcher.group())); return values; }
    private static String stem(String value) { return value.substring(0, Math.min(4, value.length())); }
    private static String fold(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('ł', 'l');
    }
    private static boolean containsAny(String text, String... values) { for (String value : values) if (text.contains(value)) return true; return false; }
    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String normalize(String value) { return value.toLowerCase(Locale.ROOT).replace('−', '-').replaceAll("\\s+", " ").trim(); }
    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) { return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true); }

    private record Fraction(BigInteger numerator, BigInteger denominator) {
        Fraction(int numerator, int denominator) { this(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator)); }
        Fraction { BigInteger gcd = numerator.gcd(denominator); numerator = numerator.divide(gcd); denominator = denominator.divide(gcd); }
        @Override public String toString() { return denominator.equals(BigInteger.ONE) ? numerator.toString() : numerator + "/" + denominator; }
    }
}
