package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tekstowe zadania geometryczne, które można rozwiązać bez odczytywania rysunku. */
final class AdvancedGeometryReasoningSolver {
    private static final String N = "\\d+(?:[.,]\\d+)?";
    private static final Pattern ADJACENT = Pattern.compile("(?:kąt\\p{L}*\\s+przyległ\\p{L}*|przyległ\\p{L}*\\s+do\\s+kąta)[^\\d]*(" + N + ")");
    private static final Pattern VERTICAL = Pattern.compile("(?:kąt\\p{L}*\\s+wierzchołkow\\p{L}*|wierzchołkow\\p{L}*\\s+do\\s+kąta)[^\\d]*(" + N + ")");
    private static final Pattern PARALLELOGRAM = Pattern.compile("równoległobok\\p{L}*[^\\d]*(?:kąt\\p{L}*[^\\d]*)?(" + N + ").*?(?:kąt\\p{L}*\\s+sąsiedn\\p{L}*|sąsiedn\\p{L}*\\s+kąt)");
    private static final Pattern ISOSCELES = Pattern.compile("trójkąt\\p{L}*\\s+równoramienn\\p{L}*.*?kąt\\p{L}*\\s+przy\\s+wierzchołku[^\\d]*(" + N + ").*?(?:kąt\\p{L}*\\s+przy\\s+podstawie|kąty\\s+przy\\s+podstawie)");
    private static final Pattern MISSING_LEG = Pattern.compile("przeciwprostokątn\\p{L}*[^\\d]*(" + N + ").*?przyprostokątn\\p{L}*[^\\d]*(" + N + ")");
    private static final Pattern TRIANGLE_45 = Pattern.compile("45\\s*°?\\s*[-–]\\s*45\\s*°?\\s*[-–]\\s*90\\s*°?.*?przyprostokątn\\p{L}*[^\\d]*(" + N + ")");
    private static final Pattern TRIANGLE_30_HYP = Pattern.compile("30\\s*°?\\s*[-–]\\s*60\\s*°?\\s*[-–]\\s*90\\s*°?.*?przeciwprostokątn\\p{L}*[^\\d]*(" + N + ")");
    private static final Pattern TRIANGLE_30_SHORT = Pattern.compile("30\\s*°?\\s*[-–]\\s*60\\s*°?\\s*[-–]\\s*90\\s*°?.*?krótsz\\p{L}*\\s+przyprostokątn\\p{L}*[^\\d]*(" + N + ")");
    private static final Pattern ANY_NUMBER = Pattern.compile(N);

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = angleRelations(raw, text);
        if (result != null) return result;
        result = triangleCondition(raw, text);
        if (result != null) return result;
        result = missingLeg(raw, text);
        if (result != null) return result;
        return specialTriangles(raw, text);
    }

    private MathHelpSolution angleRelations(String raw, String text) {
        Matcher matcher = ADJACENT.matcher(text);
        if (matcher.find()) return supplementary(raw, "Kąty przyległe", decimal(matcher.group(1)), "Kąty przyległe tworzą kąt półpełny, więc ich suma wynosi 180°.");
        matcher = VERTICAL.matcher(text);
        if (matcher.find()) {
            BigDecimal angle = decimal(matcher.group(1));
            return solution(raw, "KĄTY", "Kąty wierzchołkowe", List.of(
                    "Kąty wierzchołkowe mają równe miary.",
                    "Szukany kąt ma więc tyle samo: " + format(angle) + "°."
            ), format(angle) + "°", "Kąt ma 68°. Ile ma kąt wierzchołkowy?");
        }
        matcher = PARALLELOGRAM.matcher(text);
        if (matcher.find()) return supplementary(raw, "Kąty równoległoboku", decimal(matcher.group(1)), "Sąsiednie kąty równoległoboku sumują się do 180°.");
        matcher = ISOSCELES.matcher(text);
        if (matcher.find()) {
            BigDecimal vertex = decimal(matcher.group(1));
            BigDecimal base = BigDecimal.valueOf(180).subtract(vertex).divide(BigDecimal.valueOf(2));
            if (base.signum() <= 0) return null;
            return solution(raw, "TRÓJKĄTY", "Kąty trójkąta równoramiennego", List.of(
                    "Kąty przy podstawie trójkąta równoramiennego są równe.",
                    "Pozostaje dla nich 180° − " + format(vertex) + "° = " + format(BigDecimal.valueOf(180).subtract(vertex)) + "°.",
                    "Dzielę przez 2: każdy kąt przy podstawie ma " + format(base) + "°."
            ), format(base) + "°", "Trójkąt równoramienny ma kąt przy wierzchołku 50°. Oblicz kąt przy podstawie.");
        }
        return null;
    }

    private MathHelpSolution supplementary(String raw, String title, BigDecimal known, String rule) {
        if (known.signum() < 0 || known.compareTo(BigDecimal.valueOf(180)) > 0) return null;
        BigDecimal result = BigDecimal.valueOf(180).subtract(known);
        return solution(raw, "KĄTY", title, List.of(
                rule,
                "Obliczam 180° − " + format(known) + "° = " + format(result) + "°.",
                "Szukany kąt ma " + format(result) + "°."
        ), format(result) + "°", "Kąt przyległy do kąta 125° ma ile stopni?");
    }

    private MathHelpSolution triangleCondition(String raw, String text) {
        if (!text.contains("trójką") || !containsAny(text, "mogą tworzyć", "tworzą trójkąt", "warunek trójkąta", "istnieje trójkąt")) return null;
        List<BigDecimal> values = numbers(text);
        if (values.size() != 3) return null;
        values = values.stream().sorted().toList();
        boolean possible = values.get(0).add(values.get(1)).compareTo(values.get(2)) > 0;
        return solution(raw, "TRÓJKĄTY", "Warunek istnienia trójkąta", List.of(
                "Porządkuję boki: " + format(values.get(0)) + ", " + format(values.get(1)) + ", " + format(values.get(2)) + ".",
                "Sprawdzam sumę dwóch krótszych boków: " + format(values.get(0)) + " + " + format(values.get(1)) + " = " + format(values.get(0).add(values.get(1))) + ".",
                possible ? "Suma jest większa od najdłuższego boku, więc trójkąt istnieje." : "Suma nie jest większa od najdłuższego boku, więc trójkąt nie istnieje."
        ), possible ? "Tak" : "Nie", "Czy boki 5, 7 i 10 mogą tworzyć trójkąt?");
    }

    private MathHelpSolution missingLeg(String raw, String text) {
        if (!containsAny(text, "drugą przyprostokątn", "brakującą przyprostokątn", "oblicz przyprostokątn")) return null;
        Matcher matcher = MISSING_LEG.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal hypotenuse = decimal(matcher.group(1)), leg = decimal(matcher.group(2));
        BigDecimal square = hypotenuse.multiply(hypotenuse).subtract(leg.multiply(leg));
        if (square.signum() <= 0) return null;
        int root = (int) Math.sqrt(square.doubleValue());
        String answer = BigDecimal.valueOf(root * root).compareTo(square) == 0 ? Integer.toString(root) : "√" + format(square);
        return solution(raw, "TWIERDZENIE PITAGORASA", "Brakująca przyprostokątna", List.of(
                "Korzystam ze wzoru a² + b² = c², gdzie c jest przeciwprostokątną.",
                "Brakujący bok spełnia b² = " + format(hypotenuse) + "² − " + format(leg) + "² = " + format(square) + ".",
                "Zatem b = " + answer + "."
        ), answer, "Przeciwprostokątna ma 15, a jedna przyprostokątna 9. Oblicz drugą.");
    }

    private MathHelpSolution specialTriangles(String raw, String text) {
        Matcher matcher = TRIANGLE_45.matcher(text);
        if (matcher.find() && text.contains("przeciwprostokątn")) {
            BigDecimal leg = decimal(matcher.group(1));
            return radicalSolution(raw, "Trójkąt 45°–45°–90°", "Boki mają proporcje 1 : 1 : √2.",
                    format(leg) + "√2", "Przeciwprostokątna ma długość " + format(leg) + "√2.");
        }
        matcher = TRIANGLE_30_HYP.matcher(text);
        if (matcher.find() && text.contains("krótsz")) {
            BigDecimal hypotenuse = decimal(matcher.group(1));
            BigDecimal shortLeg = hypotenuse.divide(BigDecimal.valueOf(2));
            return radicalSolution(raw, "Trójkąt 30°–60°–90°", "Krótsza przyprostokątna jest połową przeciwprostokątnej.",
                    format(shortLeg), "Krótsza przyprostokątna ma długość " + format(shortLeg) + ".");
        }
        matcher = TRIANGLE_30_SHORT.matcher(text);
        if (matcher.find() && text.contains("dłuższ")) {
            BigDecimal shortLeg = decimal(matcher.group(1));
            return radicalSolution(raw, "Trójkąt 30°–60°–90°", "Boki mają proporcje 1 : √3 : 2.",
                    format(shortLeg) + "√3", "Dłuższa przyprostokątna ma długość " + format(shortLeg) + "√3.");
        }
        return null;
    }

    private MathHelpSolution radicalSolution(String raw, String title, String rule, String answer, String conclusion) {
        return solution(raw, "TRÓJKĄTY SZCZEGÓLNE", title, List.of(
                rule,
                "Dobieram współczynnik odpowiadający podanemu bokowi.",
                conclusion
        ), answer, "Ułóż podobne zadanie z inną długością boku.");
    }

    private static List<BigDecimal> numbers(String text) {
        Matcher matcher = ANY_NUMBER.matcher(text);
        List<BigDecimal> values = new ArrayList<>();
        while (matcher.find()) values.add(decimal(matcher.group()));
        return values;
    }

    private static boolean containsAny(String text, String... values) {
        for (String value : values) if (text.contains(value)) return true;
        return false;
    }

    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String normalize(String value) { return value.toLowerCase(Locale.ROOT).replace('−', '-').replaceAll("\\s+", " ").trim(); }
    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) {
        return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true);
    }
}
