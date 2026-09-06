package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class CurriculumRuleSolver {
    private static final String NUMBER = "-?\\d+(?:[.,]\\d+)?";
    private static final Pattern ANY_NUMBER = Pattern.compile("(?<![\\p{L}])" + NUMBER);
    private static final Pattern ROMAN_TOKEN = Pattern.compile("(?<![a-z])([ivxlcdm]{2,})(?![a-z])");
    private static final Pattern ARABIC_TO_ROMAN = Pattern.compile("(?:zapisz|zamień|przedstaw)[^\\d]{0,35}(\\d{1,4})[^\\d]{0,35}(?:rzymsk|roman)");
    private static final Pattern UNIT_CONVERSION = Pattern.compile("(" + NUMBER + ")\\s*(km|cm|mm|kg|ml|min|m|t|g|l|h|s)\\s*(?:to|=|ile\\s+(?:to|jest)?|zamień\\s+na)\\s*(?:w\\s+)?(km|cm|mm|kg|ml|min|m|t|g|l|h|s)(?![\\p{L}])");
    private static final Pattern DIVISIBILITY = Pattern.compile("czy\\s+(\\d+)\\s+(?:jest\\s+)?podziel\\p{L}*\\s+przez\\s+(\\d+)");
    private static final Pattern PERCENT_CHANGE = Pattern.compile("(?:wzros\\p{L}*|zwiększ\\p{L}*|spad\\p{L}*|zmniejsz\\p{L}*)\\s+z\\s*(" + NUMBER + ")\\s+do\\s*(" + NUMBER + ")");
    private static final Pattern REVERSE_DISCOUNT = Pattern.compile("po\\s+(?:obniżce|zniżce)\\s+(?:o\\s*)?(" + NUMBER + ")\\s*%.*?(?:wynosi|kosztuje|to)\\s*(" + NUMBER + ")");
    private static final Pattern REVERSE_INCREASE = Pattern.compile("po\\s+podwyżce\\s+(?:o\\s*)?(" + NUMBER + ")\\s*%.*?(?:wynosi|kosztuje|to)\\s*(" + NUMBER + ")");
    private static final Pattern RATIO_DIVISION = Pattern.compile("podziel\\s+(" + NUMBER + ")\\s+(?:w\\s+)?stosunku\\s+(" + NUMBER + ")\\s*:\\s*(" + NUMBER + ")");
    private static final Pattern COORDINATE = Pattern.compile("\\(\\s*(" + NUMBER + ")\\s*,\\s*(" + NUMBER + ")\\s*\\)");
    private static final Pattern OPTION_MARKER = Pattern.compile("(?:^|\\s)([a-d])\\)\\s*", Pattern.CASE_INSENSITIVE);
    private static final Map<String, UnitDefinition> UNITS = createUnits();

    MathHelpSolution solve(String rawQuestion) {
        String text = normalize(rawQuestion);
        MathHelpSolution result;

        result = romanNumerals(rawQuestion, text);
        if (result != null) return result;
        result = unitConversion(rawQuestion, text);
        if (result != null) return result;
        result = divisibilityAndFactors(rawQuestion, text);
        if (result != null) return result;
        result = percentApplications(rawQuestion, text);
        if (result != null) return result;
        result = ratioDivision(rawQuestion, text);
        if (result != null) return result;
        result = speedDistanceTime(rawQuestion, text);
        if (result != null) return result;
        result = pythagorean(rawQuestion, text);
        if (result != null) return result;
        result = circles(rawQuestion, text);
        if (result != null) return result;
        result = solidGeometry(rawQuestion, text);
        if (result != null) return result;
        result = coordinateSymmetry(rawQuestion, text);
        if (result != null) return result;
        result = statistics(rawQuestion, text);
        if (result != null) return result;
        return numberSequence(rawQuestion, text);
    }

    private MathHelpSolution romanNumerals(String raw, String text) {
        Matcher toRoman = ARABIC_TO_ROMAN.matcher(text);
        if (toRoman.find()) {
            int value = Integer.parseInt(toRoman.group(1));
            if (value < 1 || value > 3999) return null;
            String roman = toRoman(value);
            return solution(raw, "SYSTEMY ZAPISYWANIA LICZB", "Zapis liczby znakami rzymskimi", List.of(
                    "Rozkładam liczbę " + value + " na tysiące, setki, dziesiątki i jedności.",
                    "Każdą część zastępuję odpowiednim znakiem lub parą odejmującą, np. IV=4, IX=9, XL=40, XC=90, CD=400, CM=900.",
                    value + " zapisujemy jako " + roman + "."
            ), roman, "Zapisz liczbę " + Math.min(3999, value + 11) + " znakami rzymskimi.");
        }

        Matcher matcher = ROMAN_TOKEN.matcher(text);
        if (!matcher.find() || !containsAny(text, "rzymsk", "roman", "ile to", "oznacza", "odczytaj")) return null;
        String roman = matcher.group(1).toUpperCase(Locale.ROOT);
        int value = fromRoman(roman);
        if (value < 1 || value > 3999 || !toRoman(value).equals(roman)) return null;
        List<String> parts = romanParts(roman);
        return solution(raw, "SYSTEMY ZAPISYWANIA LICZB", "Odczytywanie liczby rzymskiej", List.of(
                "Korzystam z wartości: I=1, V=5, X=10, L=50, C=100, D=500, M=1000.",
                "Dzielę zapis na części: " + String.join(" + ", parts) + ".",
                roman + " = " + value + "."
        ), Integer.toString(value), "Odczytaj liczbę rzymską " + toRoman(Math.min(3999, value + 9)) + ".");
    }

    private MathHelpSolution unitConversion(String raw, String text) {
        Matcher matcher = UNIT_CONVERSION.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal value = decimal(matcher.group(1));
        String source = matcher.group(2), target = matcher.group(3);
        UnitDefinition from = UNITS.get(source), to = UNITS.get(target);
        if (from == null || to == null || !from.dimension().equals(to.dimension())) return null;
        BigDecimal base = value.multiply(from.baseFactor());
        BigDecimal result = base.divide(to.baseFactor(), 12, RoundingMode.HALF_UP).stripTrailingZeros();
        return solution(raw, "JEDNOSTKI I POMIARY", "Zamiana jednostek", List.of(
                "Sprowadzam " + source + " i " + target + " do tej samej jednostki bazowej.",
                format(value) + " " + source + " = " + format(base) + " jednostek bazowych.",
                "Po przeliczeniu otrzymuję " + format(result) + " " + target + "."
        ), format(result) + " " + target, "Zamień " + format(value.add(BigDecimal.ONE)) + " " + source + " na " + target + ".");
    }

    private MathHelpSolution divisibilityAndFactors(String raw, String text) {
        List<BigDecimal> values = numbers(text);
        if ((text.contains("nwd") || text.contains("największy wspólny dzielnik")) && values.size() >= 2) {
            BigInteger a = values.get(0).toBigIntegerExact().abs(), b = values.get(1).toBigIntegerExact().abs();
            BigInteger gcd = a.gcd(b);
            return solution(raw, "WŁASNOŚCI LICZB NATURALNYCH", "Największy wspólny dzielnik", List.of(
                    "Rozkładam obie liczby na czynniki albo stosuję algorytm Euklidesa.",
                    "Największa liczba dzieląca jednocześnie " + a + " i " + b + " to " + gcd + ".",
                    "NWD(" + a + ", " + b + ") = " + gcd + "."
            ), gcd.toString(), "Oblicz NWD(" + a.add(BigInteger.valueOf(6)) + ", " + b.add(BigInteger.valueOf(6)) + ").");
        }
        if ((text.contains("nww") || text.contains("najmniejsza wspólna wielokrotność")) && values.size() >= 2) {
            BigInteger a = values.get(0).toBigIntegerExact().abs(), b = values.get(1).toBigIntegerExact().abs();
            if (a.signum() == 0 || b.signum() == 0) return null;
            BigInteger gcd = a.gcd(b), lcm = a.divide(gcd).multiply(b);
            return solution(raw, "WŁASNOŚCI LICZB NATURALNYCH", "Najmniejsza wspólna wielokrotność", List.of(
                    "Najpierw obliczam NWD(" + a + ", " + b + ") = " + gcd + ".",
                    "Korzystam ze wzoru NWW(a,b) = a·b ÷ NWD(a,b).",
                    "NWW(" + a + ", " + b + ") = " + lcm + "."
            ), lcm.toString(), "Oblicz NWW(" + a.add(BigInteger.TWO) + ", " + b.add(BigInteger.TWO) + ").");
        }
        Matcher divisible = DIVISIBILITY.matcher(text);
        if (!divisible.find()) return null;
        BigInteger number = new BigInteger(divisible.group(1)), divisor = new BigInteger(divisible.group(2));
        if (divisor.signum() == 0) return null;
        BigInteger remainder = number.remainder(divisor.abs());
        boolean yes = remainder.signum() == 0;
        return solution(raw, "WŁASNOŚCI LICZB NATURALNYCH", "Cecha podzielności", List.of(
                "Dzielę " + number + " przez " + divisor + " i sprawdzam resztę.",
                number + " : " + divisor + " daje resztę " + remainder.abs() + ".",
                yes ? "Reszta wynosi 0, więc liczba jest podzielna." : "Reszta nie wynosi 0, więc liczba nie jest podzielna."
        ), yes ? "Tak" : "Nie", "Sprawdź, czy " + number.add(BigInteger.valueOf(3)) + " jest podzielne przez " + divisor + ".");
    }

    private MathHelpSolution percentApplications(String raw, String text) {
        Matcher discount = REVERSE_DISCOUNT.matcher(text);
        if (discount.find()) return reversePercent(raw, discount.group(1), discount.group(2), false);
        Matcher increase = REVERSE_INCREASE.matcher(text);
        if (increase.find()) return reversePercent(raw, increase.group(1), increase.group(2), true);
        Matcher change = PERCENT_CHANGE.matcher(text);
        if (!change.find() || !text.contains("procent")) return null;
        BigDecimal start = decimal(change.group(1)), end = decimal(change.group(2));
        if (start.signum() == 0) return null;
        BigDecimal difference = end.subtract(start);
        BigDecimal percent = difference.abs().multiply(BigDecimal.valueOf(100)).divide(start.abs(), 10, RoundingMode.HALF_UP);
        return solution(raw, "PROCENTY", "Zmiana procentowa", List.of(
                "Obliczam zmianę wartości: " + format(end) + " − " + format(start) + " = " + format(difference) + ".",
                "Dzielę zmianę przez wartość początkową: " + format(difference.abs()) + " ÷ " + format(start.abs()) + ".",
                "Mnożę przez 100%, więc zmiana wynosi " + format(percent) + "%."
        ), format(percent) + "%", "Wartość wzrosła z " + format(start.add(BigDecimal.TEN)) + " do " + format(end.add(BigDecimal.valueOf(15))) + ". O ile procent?");
    }

    private MathHelpSolution reversePercent(String raw, String percentText, String finalText, boolean increase) {
        BigDecimal percent = decimal(percentText), finalValue = decimal(finalText);
        BigDecimal factor = BigDecimal.ONE.add((increase ? percent : percent.negate()).divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP));
        if (factor.signum() <= 0) return null;
        BigDecimal initial = finalValue.divide(factor, 10, RoundingMode.HALF_UP);
        return solution(raw, "PROCENTY", "Odtwarzanie wartości początkowej", List.of(
                (increase ? "Po podwyżce" : "Po obniżce") + " pozostaje mnożnik " + format(factor) + ".",
                "Wartość końcowa spełnia równanie: wartość początkowa · " + format(factor) + " = " + format(finalValue) + ".",
                "Dzielę przez " + format(factor) + " i otrzymuję " + format(initial) + "."
        ), format(initial), "Po " + (increase ? "podwyżce" : "obniżce") + " o " + format(percent) + "% wartość wynosi " + format(finalValue.add(BigDecimal.valueOf(20))) + ". Oblicz wartość początkową.");
    }

    private MathHelpSolution ratioDivision(String raw, String text) {
        Matcher matcher = RATIO_DIVISION.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal total = decimal(matcher.group(1)), firstRatio = decimal(matcher.group(2)), secondRatio = decimal(matcher.group(3));
        BigDecimal ratioSum = firstRatio.add(secondRatio);
        if (ratioSum.signum() == 0) return null;
        BigDecimal onePart = total.divide(ratioSum, 10, RoundingMode.HALF_UP);
        BigDecimal first = onePart.multiply(firstRatio), second = onePart.multiply(secondRatio);
        BigDecimal requested = text.contains("mniejsz") ? first.min(second) : text.contains("większ") ? first.max(second) : null;
        String answer = requested == null ? format(first) + " i " + format(second) : format(requested);
        return solution(raw, "PROPORCJE", "Podział w podanym stosunku", List.of(
                "Dodaję liczby w stosunku: " + format(firstRatio) + " + " + format(secondRatio) + " = " + format(ratioSum) + " części.",
                "Jedna część ma wartość " + format(total) + " ÷ " + format(ratioSum) + " = " + format(onePart) + ".",
                "Otrzymuję części " + format(first) + " oraz " + format(second) + "."
        ), answer, "Podziel " + format(total.add(BigDecimal.valueOf(40))) + " w stosunku " + format(firstRatio) + ":" + format(secondRatio) + ".");
    }

    private MathHelpSolution speedDistanceTime(String raw, String text) {
        if (!containsAny(text, "prędko", "droga", "czas") || !text.contains("km")) return null;
        Matcher speedMatcher = Pattern.compile("(" + NUMBER + ")\\s*km/h").matcher(text);
        Matcher distanceMatcher = Pattern.compile("(" + NUMBER + ")\\s*km(?!/)").matcher(text);
        Matcher timeMatcher = Pattern.compile("(" + NUMBER + ")\\s*(?:h|godzin\\p{L}*)").matcher(text);
        boolean hasSpeed = speedMatcher.find(), hasDistance = distanceMatcher.find(), hasTime = timeMatcher.find();
        if (text.contains("drog") && hasSpeed && hasTime) {
            BigDecimal speed = decimal(speedMatcher.group(1)), time = decimal(timeMatcher.group(1)), distance = speed.multiply(time);
            return formulaSolution(raw, "PRĘDKOŚĆ, DROGA, CZAS", "Obliczanie drogi", "s = v · t", speed + " · " + time, distance, "km");
        }
        if (text.contains("prędko") && hasDistance && hasTime) {
            BigDecimal distance = decimal(distanceMatcher.group(1)), time = decimal(timeMatcher.group(1));
            if (time.signum() == 0) return null;
            BigDecimal speed = distance.divide(time, 10, RoundingMode.HALF_UP);
            return formulaSolution(raw, "PRĘDKOŚĆ, DROGA, CZAS", "Obliczanie prędkości", "v = s ÷ t", distance + " ÷ " + time, speed, "km/h");
        }
        if (text.contains("czas") && hasDistance && hasSpeed) {
            BigDecimal distance = decimal(distanceMatcher.group(1)), speed = decimal(speedMatcher.group(1));
            if (speed.signum() == 0) return null;
            BigDecimal time = distance.divide(speed, 10, RoundingMode.HALF_UP);
            return formulaSolution(raw, "PRĘDKOŚĆ, DROGA, CZAS", "Obliczanie czasu", "t = s ÷ v", distance + " ÷ " + speed, time, "h");
        }
        return null;
    }

    private MathHelpSolution pythagorean(String raw, String text) {
        if (!containsAny(text, "pitagoras", "przeciwprostokątn", "trójkąt prostokątn")) return null;
        List<BigDecimal> values = numbers(beforeOptions(text));
        if (values.size() != 2) return null;
        BigDecimal a = values.get(0).abs(), b = values.get(1).abs();
        BigDecimal sum = a.multiply(a).add(b.multiply(b));
        int integerRoot = (int) Math.sqrt(sum.doubleValue());
        String answer = BigDecimal.valueOf(integerRoot).multiply(BigDecimal.valueOf(integerRoot)).compareTo(sum) == 0
                ? Integer.toString(integerRoot) : "√" + format(sum);
        return solution(raw, "TWIERDZENIE PITAGORASA", "Długość przeciwprostokątnej", List.of(
                "Korzystam ze wzoru c² = a² + b².",
                "c² = " + format(a) + "² + " + format(b) + "² = " + format(sum) + ".",
                "c = " + answer + "."
        ), answer, "Oblicz przeciwprostokątną trójkąta o przyprostokątnych " + format(a.add(BigDecimal.ONE)) + " i " + format(b.add(BigDecimal.ONE)) + ".");
    }

    private MathHelpSolution circles(String raw, String text) {
        if (!containsAny(text, "koła", "okręgu", "okrąg")) return null;
        List<BigDecimal> values = numbers(beforeOptions(text));
        if (values.isEmpty()) return null;
        BigDecimal given = values.get(0).abs();
        boolean diameter = text.contains("średnic");
        BigDecimal radius = diameter ? given.divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP) : given;
        if (text.contains("pole")) {
            BigDecimal coefficient = radius.multiply(radius);
            return solution(raw, "KOŁA I OKRĘGI", "Pole koła", List.of(
                    diameter ? "Najpierw obliczam promień: r = " + format(given) + " ÷ 2 = " + format(radius) + "." : "Promień wynosi r = " + format(radius) + ".",
                    "Korzystam ze wzoru P = πr².",
                    "P = π · " + format(radius) + "² = " + format(coefficient) + "π."
            ), format(coefficient) + "π", "Oblicz pole koła o promieniu " + format(radius.add(BigDecimal.ONE)) + ".");
        }
        if (containsAny(text, "długość", "obwód")) {
            BigDecimal coefficient = radius.multiply(BigDecimal.valueOf(2));
            return solution(raw, "KOŁA I OKRĘGI", "Długość okręgu", List.of(
                    diameter ? "Średnica wynosi d = " + format(given) + "." : "Promień wynosi r = " + format(radius) + ".",
                    diameter ? "Korzystam ze wzoru L = πd." : "Korzystam ze wzoru L = 2πr.",
                    "L = " + format(coefficient) + "π."
            ), format(coefficient) + "π", "Oblicz długość okręgu o promieniu " + format(radius.add(BigDecimal.ONE)) + ".");
        }
        return null;
    }

    private MathHelpSolution solidGeometry(String raw, String text) {
        if (!text.contains("objętość")) return null;
        List<BigDecimal> values = numbers(beforeOptions(text));
        if (text.contains("prostopadłościan") && values.size() >= 3) {
            BigDecimal volume = values.get(0).multiply(values.get(1)).multiply(values.get(2));
            return volumeSolution(raw, "Prostopadłościan", "V = a · b · c", values.get(0) + " · " + values.get(1) + " · " + values.get(2), volume);
        }
        if (text.contains("sześcian") && !values.isEmpty()) {
            BigDecimal side = values.get(0), volume = side.pow(3);
            return volumeSolution(raw, "Sześcian", "V = a³", format(side) + "³", volume);
        }
        if (text.contains("ostrosłup") && values.size() >= 2) {
            BigDecimal volume = values.get(0).multiply(values.get(1)).divide(BigDecimal.valueOf(3), 10, RoundingMode.HALF_UP);
            return volumeSolution(raw, "Ostrosłup", "V = Pp · H ÷ 3", values.get(0) + " · " + values.get(1) + " ÷ 3", volume);
        }
        if (text.contains("graniastosłup") && values.size() >= 2) {
            BigDecimal volume = values.get(0).multiply(values.get(1));
            return volumeSolution(raw, "Graniastosłup", "V = Pp · H", values.get(0) + " · " + values.get(1), volume);
        }
        return null;
    }

    private MathHelpSolution coordinateSymmetry(String raw, String text) {
        if (!containsAny(text, "odbij", "symetri") || !containsAny(text, "osi ox", "osi oy", "początku układu")) return null;
        Matcher point = COORDINATE.matcher(text);
        if (!point.find()) return null;
        BigDecimal x = decimal(point.group(1)), y = decimal(point.group(2));
        BigDecimal resultX = text.contains("osi oy") || text.contains("początku układu") ? x.negate() : x;
        BigDecimal resultY = text.contains("osi ox") || text.contains("początku układu") ? y.negate() : y;
        String answer = "(" + format(resultX) + "," + format(resultY) + ")";
        String rule = text.contains("początku układu") ? "zmieniam znaki obu współrzędnych" : text.contains("osi oy") ? "zmieniam znak współrzędnej x" : "zmieniam znak współrzędnej y";
        return solution(raw, "SYMETRIE", "Odbicie punktu w układzie współrzędnych", List.of(
                "Punkt początkowy to (" + format(x) + "," + format(y) + ").",
                "Przy tym odbiciu " + rule + ".",
                "Obrazem punktu jest " + answer + "."
        ), answer, "Odbij punkt (" + format(x.add(BigDecimal.ONE)) + "," + format(y.subtract(BigDecimal.ONE)) + ") względem osi OY.");
    }

    private MathHelpSolution statistics(String raw, String text) {
        if (!containsAny(text, "median", "rozstęp", "dominant")) return null;
        List<BigDecimal> values = numbers(beforeOptions(text));
        if (values.size() < 2) return null;
        values = values.stream().sorted().toList();
        if (text.contains("median")) {
            int middle = values.size() / 2;
            BigDecimal median = values.size() % 2 == 1 ? values.get(middle)
                    : values.get(middle - 1).add(values.get(middle)).divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP);
            return solution(raw, "STATYSTYKA", "Mediana zestawu danych", List.of(
                    "Porządkuję liczby rosnąco: " + join(values) + ".",
                    values.size() % 2 == 1 ? "Wybieram środkową liczbę." : "Liczę średnią dwóch środkowych liczb.",
                    "Mediana wynosi " + format(median) + "."
            ), format(median), "Oblicz medianę liczb 3, 7, 8, 10, 12.");
        }
        if (text.contains("rozstęp")) {
            BigDecimal range = values.get(values.size() - 1).subtract(values.get(0));
            return solution(raw, "STATYSTYKA", "Rozstęp danych", List.of(
                    "Najmniejsza wartość to " + format(values.get(0)) + ".",
                    "Największa wartość to " + format(values.get(values.size() - 1)) + ".",
                    "Rozstęp: " + format(values.get(values.size() - 1)) + " − " + format(values.get(0)) + " = " + format(range) + "."
            ), format(range), "Oblicz rozstęp liczb 4, 9, 11, 18.");
        }
        Map<BigDecimal, Integer> counts = new HashMap<>();
        values.forEach(value -> counts.merge(value, 1, Integer::sum));
        int highest = counts.values().stream().max(Integer::compareTo).orElse(1);
        List<BigDecimal> modes = counts.entrySet().stream().filter(entry -> entry.getValue() == highest).map(Map.Entry::getKey).sorted().toList();
        if (highest == 1 || modes.size() != 1) return null;
        BigDecimal mode = modes.get(0);
        return solution(raw, "STATYSTYKA", "Dominanta zestawu danych", List.of(
                "Liczą, ile razy występuje każda wartość.",
                "Najczęściej, bo " + highest + " razy, występuje " + format(mode) + ".",
                "Dominanta wynosi " + format(mode) + "."
        ), format(mode), "Znajdź dominantę liczb 2, 3, 3, 5, 7.");
    }

    private MathHelpSolution numberSequence(String raw, String text) {
        if (!containsAny(text, "uzupełnij", "następna liczba", "ciąg") || !text.contains("?")) return null;
        List<BigDecimal> values = numbers(beforeOptions(text));
        if (values.size() < 3) return null;
        BigDecimal difference = values.get(1).subtract(values.get(0));
        for (int index = 2; index < values.size(); index++) {
            if (values.get(index).subtract(values.get(index - 1)).compareTo(difference) != 0) return null;
        }
        BigDecimal next = values.get(values.size() - 1).add(difference);
        return solution(raw, "LICZBY I WZORY", "Ciąg o stałej różnicy", List.of(
                "Sprawdzam różnicę między kolejnymi wyrazami: wynosi " + format(difference) + ".",
                "Ta sama różnica powtarza się w całym podanym fragmencie.",
                "Dodaję " + format(difference) + " do ostatniej liczby i otrzymuję " + format(next) + "."
        ), format(next), "Uzupełnij ciąg: 5, 9, 13, 17, ?");
    }

    private MathHelpSolution formulaSolution(String raw, String topic, String title, String formula, String substitution, BigDecimal result, String unit) {
        return solution(raw, topic, title, List.of(
                "Wybieram wzór: " + formula + ".",
                "Podstawiam dane: " + substitution + ".",
                "Otrzymuję " + format(result) + " " + unit + "."
        ), format(result) + " " + unit, "Ułóż podobne zadanie z innymi danymi.");
    }

    private MathHelpSolution volumeSolution(String raw, String solid, String formula, String substitution, BigDecimal volume) {
        return solution(raw, "FIGURY PRZESTRZENNE", "Objętość — " + solid, List.of(
                "Wybieram wzór: " + formula + ".",
                "Podstawiam dane: " + substitution + ".",
                "Objętość wynosi " + format(volume) + " jednostek sześciennych."
        ), format(volume), "Oblicz objętość podobnej bryły z innymi wymiarami.");
    }

    private MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) {
        return new MathHelpSolution(topic, title, steps, attachOption(raw, answer), similar, true);
    }

    private static String attachOption(String raw, String answer) {
        Matcher marker = OPTION_MARKER.matcher(raw);
        List<OptionPosition> positions = new ArrayList<>();
        while (marker.find()) positions.add(new OptionPosition(marker.group(1).toUpperCase(Locale.ROOT), marker.start(), marker.end()));
        if (positions.size() < 2) return answer;
        String normalizedAnswer = normalizeComparable(answer);
        for (int index = 0; index < positions.size(); index++) {
            OptionPosition current = positions.get(index);
            int end = index + 1 < positions.size() ? positions.get(index + 1).start() : raw.length();
            String option = normalizeComparable(raw.substring(current.valueStart(), end));
            if (option.equals(normalizedAnswer) || option.startsWith(normalizedAnswer)) return current.label() + ") " + answer;
        }
        return answer;
    }

    private static String beforeOptions(String text) {
        Matcher matcher = OPTION_MARKER.matcher(text);
        return matcher.find() ? text.substring(0, matcher.start()) : text;
    }

    private static List<BigDecimal> numbers(String text) {
        Matcher matcher = ANY_NUMBER.matcher(text);
        List<BigDecimal> values = new ArrayList<>();
        while (matcher.find()) values.add(decimal(matcher.group()));
        return values;
    }

    private static Map<String, UnitDefinition> createUnits() {
        Map<String, UnitDefinition> units = new HashMap<>();
        units.put("km", new UnitDefinition("length", BigDecimal.valueOf(1000)));
        units.put("m", new UnitDefinition("length", BigDecimal.ONE));
        units.put("cm", new UnitDefinition("length", new BigDecimal("0.01")));
        units.put("mm", new UnitDefinition("length", new BigDecimal("0.001")));
        units.put("t", new UnitDefinition("mass", BigDecimal.valueOf(1000)));
        units.put("kg", new UnitDefinition("mass", BigDecimal.ONE));
        units.put("g", new UnitDefinition("mass", new BigDecimal("0.001")));
        units.put("l", new UnitDefinition("capacity", BigDecimal.ONE));
        units.put("ml", new UnitDefinition("capacity", new BigDecimal("0.001")));
        units.put("h", new UnitDefinition("time", BigDecimal.valueOf(3600)));
        units.put("min", new UnitDefinition("time", BigDecimal.valueOf(60)));
        units.put("s", new UnitDefinition("time", BigDecimal.ONE));
        return Map.copyOf(units);
    }

    private static int fromRoman(String roman) {
        int total = 0;
        for (int index = 0; index < roman.length(); index++) {
            int current = romanValue(roman.charAt(index));
            int next = index + 1 < roman.length() ? romanValue(roman.charAt(index + 1)) : 0;
            total += current < next ? -current : current;
        }
        return total;
    }

    private static List<String> romanParts(String roman) {
        String[] symbols = {"CM", "CD", "XC", "XL", "IX", "IV", "M", "D", "C", "L", "X", "V", "I"};
        int[] values = {900, 400, 90, 40, 9, 4, 1000, 500, 100, 50, 10, 5, 1};
        List<String> parts = new ArrayList<>();
        int index = 0;
        while (index < roman.length()) {
            boolean matched = false;
            for (int symbolIndex = 0; symbolIndex < symbols.length; symbolIndex++) {
                if (roman.startsWith(symbols[symbolIndex], index)) {
                    parts.add(symbols[symbolIndex] + "(" + values[symbolIndex] + ")");
                    index += symbols[symbolIndex].length();
                    matched = true;
                    break;
                }
            }
            if (!matched) return List.of();
        }
        return parts;
    }

    private static int romanValue(char value) {
        return switch (value) { case 'I' -> 1; case 'V' -> 5; case 'X' -> 10; case 'L' -> 50; case 'C' -> 100; case 'D' -> 500; case 'M' -> 1000; default -> 0; };
    }

    private static String toRoman(int value) {
        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] symbols = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < values.length; index++) {
            while (value >= values[index]) {
                result.append(symbols[index]);
                value -= values[index];
            }
        }
        return result.toString();
    }

    private static String join(List<BigDecimal> values) { return values.stream().map(CurriculumRuleSolver::format).reduce((a, b) -> a + ", " + b).orElse(""); }
    private static boolean containsAny(String text, String... values) { for (String value : values) if (text.contains(value)) return true; return false; }
    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String normalize(String value) { return value.toLowerCase(Locale.ROOT).replace('×', '*').replace('·', '*').replace('÷', '/').replace('−', '-').replaceAll("\\s+", " ").trim(); }
    private static String normalizeComparable(String value) { return normalize(value).replaceAll("[^\\p{L}\\p{N}+\\-*/:=%π²³]", ""); }

    private record UnitDefinition(String dimension, BigDecimal baseFactor) {}
    private record OptionPosition(String label, int start, int valueStart) {}
}
