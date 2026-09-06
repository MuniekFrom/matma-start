package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Wieloetapowe, jednoznaczne zadania tekstowe i rachunkowe z klas 5–8. */
final class ExtendedCurriculumProblemSolver {
    private static final String N = "-?\\d+(?:[.,]\\d+)?";
    private static final String C = "-?(?:\\d+(?:[.,]\\d+)?)?";
    private static final Pattern MIXED_OPERATION = Pattern.compile(
            "(\\d+)\\s+(\\d+)\\s*/\\s*(\\d+)\\s*([+\\-*:÷·×])\\s*(?:(\\d+)\\s+)?(\\d+)\\s*/\\s*(\\d+)");
    private static final Pattern REMAINDER_LIST = Pattern.compile(
            "liczb\\p{L}*\\s*[:]?\\s*(\\d+(?:\\s*[,;]\\s*\\d+){1,20}).*?dzieleni\\p{L}*\\s+przez\\s+(\\d+).*?reszt\\p{L}*\\s+(\\d+)");
    private static final Pattern LINEAR_INEQUALITY = Pattern.compile(
            "(" + C + ")\\s*\\*?x\\s*([+-])\\s*(" + N + ")\\s*(<=|>=|<|>|≤|≥)\\s*(?:(" + C + ")\\s*\\*?x\\s*([+-])\\s*(" + N + ")|(" + N + "))");
    private static final Pattern CONSECUTIVE = Pattern.compile(
            "(?:suma\\s+)?(dwóch|trzech|czterech)\\s+kolejn\\p{L}*\\s+liczb\\p{L}*.*?(?:wynosi|jest\\s+równa)\\s*(" + N + ")");
    private static final Pattern RATIO_GROUPS = Pattern.compile(
            "stosunek\\s+([\\p{L}-]+)\\s+do\\s+([\\p{L}-]+)\\s+(?:wynosi|jest\\s+równy)\\s*(\\d+)\\s*:\\s*(\\d+).*?(?:razem|łącznie|ogółem|w\\s+sumie)[^\\d]*(\\d+)");
    private static final Pattern TOTAL_TICKETS = Pattern.compile(
            "(?:sprzedano|kupiono|było|razem|łącznie)[^\\d]{0,35}(\\d+)\\s+bilet\\p{L}*");
    private static final Pattern NORMAL_PRICE = Pattern.compile(
            "bilet\\p{L}*\\s+normaln\\p{L}*[^\\d]*(" + N + ")\\s*zł");
    private static final Pattern REDUCED_PRICE = Pattern.compile(
            "bilet\\p{L}*\\s+ulgow\\p{L}*[^\\d]*(" + N + ")\\s*zł");
    private static final Pattern REVENUE = Pattern.compile(
            "(?:utarg|wpływ\\p{L}*|zapłacono\\s+łącznie|kosztowały\\s+razem)[^\\d]*(" + N + ")\\s*zł");
    private static final Pattern FIRST_TERM = Pattern.compile(
            "(?:pierwsz\\p{L}*\\s+wyraz|a1|a₁)[^\\d-]*(" + N + ")");
    private static final Pattern DIFFERENCE = Pattern.compile(
            "(?:różnic\\p{L}*\\s+(?:ciągu\\s+)?(?:wynosi|jest)|r\\s*=)[^\\d-]*(" + N + ")");
    private static final Pattern NTH_TERM = Pattern.compile(
            "(?:oblicz|wyznacz|podaj)[^.!?]{0,30}?(\\d+)[.]?\\s*(?:wyraz|element)");
    private static final Pattern SUM_TERMS = Pattern.compile(
            "(?:sum\\p{L}*|suma)[^.!?]{0,30}?(?:(\\d+)\\s+(?:początkow\\p{L}*|pierwsz\\p{L}*)|(?:początkow\\p{L}*|pierwsz\\p{L}*)\\s+(\\d+))\\s+(?:wyraz\\p{L}*|element\\p{L}*)");
    private static final Pattern POINT = Pattern.compile(
            "[a-z]?\\s*\\(\\s*(" + N + ")\\s*[,;]\\s*(" + N + ")\\s*\\)");
    private static final Pattern SIMILAR_SIDES = Pattern.compile(
            "bok\\p{L}*[^\\d]*(" + N + ").*?odpowiada\\p{L}*[^\\d]*(" + N + ").*?(?:inny|drugi)\\s+bok\\p{L}*\\s+(?:pierwsz\\p{L}*\\s+)?[^\\d]*(" + N + ")");
    private static final Pattern CUBOID_EDGES = Pattern.compile(
            "prostopadłościan\\p{L}*.*?(?:krawędzi\\p{L}*|wymiar\\p{L}*)[^\\d]*(" + N + ")[^\\d]+(" + N + ")[^\\d]+(" + N + ")");
    private static final Pattern INVERSE_WORK = Pattern.compile(
            "(\\d+)\\s+(robotnik\\p{L}*|maszyn\\p{L}*|kran\\p{L}*).*?(\\d+)\\s+(dni|godzin\\p{L}*|minut\\p{L}*).*?ile\\s+\\4.*?(\\d+)\\s+\\2");
    private static final Pattern TWO_ROUTE_PARTS = Pattern.compile(
            "(?:przejechał\\p{L}*|pokonał\\p{L}*|przebył\\p{L}*)[^\\d]*(" + N + ")\\s*km.*?(?:w|przez)\\s*(" + N + ")\\s*(?:h|godzin\\p{L}*).*?(?:następnie|potem|a\\s+potem|a\\s+następnie).*?(?:przejechał\\p{L}*|pokonał\\p{L}*|przebył\\p{L}*)?[^\\d]*(" + N + ")\\s*km.*?(?:w|przez)\\s*(" + N + ")\\s*(?:h|godzin\\p{L}*)");
    private static final Pattern FRACTION = Pattern.compile("(\\d+)\\s*/\\s*(\\d+)");
    private static final Pattern WEIGHTED_AVERAGE = Pattern.compile(
            "(\\d+)\\s+(?:ocen\\p{L}*|wynik\\p{L}*)\\s+(?:równ\\p{L}*|po|o\\s+wartości)\\s*(" + N + ").*?(\\d+)\\s+(?:ocen\\p{L}*|wynik\\p{L}*)\\s+(?:równ\\p{L}*|po|o\\s+wartości)\\s*(" + N + ")");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = remainderChoice(raw, text);
        if (result != null) return result;
        result = mixedNumbers(raw, text);
        if (result != null) return result;
        result = inequality(raw, text);
        if (result != null) return result;
        result = consecutiveNumbers(raw, text);
        if (result != null) return result;
        result = ratioGroups(raw, text);
        if (result != null) return result;
        result = ticketSystem(raw, text);
        if (result != null) return result;
        result = fractionOfRemainder(raw, text);
        if (result != null) return result;
        result = arithmeticSequence(raw, text);
        if (result != null) return result;
        result = coordinateMidpoint(raw, text);
        if (result != null) return result;
        result = similarFigures(raw, text);
        if (result != null) return result;
        result = cuboidDiagonal(raw, text);
        if (result != null) return result;
        result = inverseProportion(raw, text);
        if (result != null) return result;
        result = segmentedAverageSpeed(raw, text);
        if (result != null) return result;
        return weightedAverage(raw, text);
    }

    private MathHelpSolution remainderChoice(String raw, String text) {
        Matcher matcher = REMAINDER_LIST.matcher(text);
        if (!matcher.find()) return null;
        int divisor = Integer.parseInt(matcher.group(2));
        int remainder = Integer.parseInt(matcher.group(3));
        if (divisor <= 0 || remainder < 0 || remainder >= divisor) return null;
        List<Integer> candidates = Pattern.compile("\\d+").matcher(matcher.group(1)).results()
                .map(result -> Integer.parseInt(result.group())).toList();
        List<Integer> matching = candidates.stream().filter(value -> value % divisor == remainder).toList();
        if (matching.size() != 1) return null;
        int answer = matching.getFirst();
        List<String> checks = candidates.stream()
                .map(value -> value + " : " + divisor + " daje resztę " + (value % divisor))
                .toList();
        return solution(raw, "DZIELENIE Z RESZTĄ", "Wybór liczby o wskazanej reszcie", List.of(
                "Sprawdzam resztę z dzielenia każdej podanej liczby przez " + divisor + ".",
                String.join("; ", checks) + ".",
                "Tylko liczba " + answer + " daje resztę " + remainder + "."
        ), Integer.toString(answer), "Spośród liczb 43, 45, 47 i 49 wskaż tę, która przy dzieleniu przez 5 daje resztę 2.");
    }

    private MathHelpSolution mixedNumbers(String raw, String text) {
        Matcher matcher = MIXED_OPERATION.matcher(text);
        if (!matcher.find()) return null;
        Fraction first = Fraction.mixed(matcher.group(1), matcher.group(2), matcher.group(3));
        Fraction second = matcher.group(5) == null
                ? new Fraction(new BigInteger(matcher.group(6)), new BigInteger(matcher.group(7)))
                : Fraction.mixed(matcher.group(5), matcher.group(6), matcher.group(7));
        String operator = matcher.group(4);
        Fraction result;
        try {
            result = switch (operator) {
                case "+" -> first.add(second);
                case "-" -> first.subtract(second);
                case "*", "·", "×" -> first.multiply(second);
                case ":", "÷" -> first.divide(second);
                default -> throw new IllegalArgumentException();
            };
        } catch (ArithmeticException exception) {
            return null;
        }
        String answer = containsAny(text, "liczbę mieszaną", "postać mieszaną") ? result.asMixed() : result.toString();
        return solution(raw, "UŁAMKI", "Działanie na liczbach mieszanych", List.of(
                "Zamieniam liczby mieszane na ułamki niewłaściwe: " + first + " oraz " + second + ".",
                "Wykonuję działanie " + first + " " + displayOperator(operator) + " " + second + ".",
                "Skracam wynik i otrzymuję " + result + (result.isImproper() ? ", czyli " + result.asMixed() : "") + "."
        ), answer, "Oblicz 2 1/3 + 1 5/6 i podaj wynik jako liczbę mieszaną.");
    }

    private MathHelpSolution inequality(String raw, String text) {
        if (!containsAny(text, "nierówno", "<", ">", "≤", "≥")) return null;
        Matcher matcher = LINEAR_INEQUALITY.matcher(text.replace(" ", ""));
        if (!matcher.find()) return null;
        Fraction a = coefficient(matcher.group(1));
        Fraction b = signed(matcher.group(2), matcher.group(3));
        String relation = normalizeRelation(matcher.group(4));
        Fraction c;
        Fraction d;
        if (matcher.group(8) != null) {
            c = Fraction.ZERO;
            d = Fraction.decimal(matcher.group(8));
        } else {
            c = coefficient(matcher.group(5));
            d = signed(matcher.group(6), matcher.group(7));
        }
        Fraction xCoefficient = a.subtract(c);
        Fraction constant = d.subtract(b);
        if (xCoefficient.isZero()) return null;
        if (xCoefficient.signum() < 0) relation = reverse(relation);
        Fraction boundary = constant.divide(xCoefficient);
        return solution(raw, "NIERÓWNOŚCI", "Nierówność liniowa", List.of(
                "Przenoszę wyrazy z x na lewą stronę, a liczby na prawą: " + xCoefficient + "x " + relation + " " + constant + ".",
                "Dzielę obie strony przez " + xCoefficient.abs() + (xCoefficient.signum() < 0 ? " i odwracam znak nierówności." : "."),
                "Otrzymuję x " + relation + " " + boundary + "."
        ), "x " + relation + " " + boundary, "Rozwiąż nierówność 4x - 7 < 13.");
    }

    private MathHelpSolution consecutiveNumbers(String raw, String text) {
        Matcher matcher = CONSECUTIVE.matcher(text);
        if (!matcher.find()) return null;
        int count = switch (matcher.group(1)) { case "dwóch" -> 2; case "trzech" -> 3; default -> 4; };
        BigDecimal sum = decimal(matcher.group(2));
        BigDecimal offset = BigDecimal.valueOf((long) count * (count - 1) / 2);
        BigDecimal first = sum.subtract(offset).divide(BigDecimal.valueOf(count), 12, RoundingMode.HALF_UP);
        if (first.stripTrailingZeros().scale() > 0) return null;
        List<BigDecimal> values = new ArrayList<>();
        for (int i = 0; i < count; i++) values.add(first.add(BigDecimal.valueOf(i)));
        String answer = values.stream().map(ExtendedCurriculumProblemSolver::format).reduce((a, b) -> a + ", " + b).orElse("");
        return solution(raw, "RÓWNANIA", "Kolejne liczby o podanej sumie", List.of(
                "Pierwszą liczbę oznaczam przez x, a kolejne przez x + 1, x + 2 itd.",
                "Po zsumowaniu otrzymuję " + count + "x + " + format(offset) + " = " + format(sum) + ".",
                "Stąd x = " + format(first) + ", więc liczby to " + answer + "."
        ), answer, "Suma trzech kolejnych liczb całkowitych wynosi 42. Znajdź te liczby.");
    }

    private MathHelpSolution ratioGroups(String raw, String text) {
        Matcher matcher = RATIO_GROUPS.matcher(text);
        if (!matcher.find()) return null;
        String firstName = matcher.group(1), secondName = matcher.group(2);
        int firstRatio = Integer.parseInt(matcher.group(3)), secondRatio = Integer.parseInt(matcher.group(4));
        int total = Integer.parseInt(matcher.group(5));
        int ratioSum = firstRatio + secondRatio;
        if (ratioSum <= 0 || total % ratioSum != 0) return null;
        int unit = total / ratioSum, first = unit * firstRatio, second = unit * secondRatio;
        Integer requested = requestedGroup(text, firstName, secondName, first, second);
        String answer = requested == null ? firstName + ": " + first + ", " + secondName + ": " + second : requested.toString();
        return solution(raw, "STOSUNKI I PROPORCJE", "Liczebność grup z podanego stosunku", List.of(
                "Dodaję części stosunku: " + firstRatio + " + " + secondRatio + " = " + ratioSum + ".",
                "Jedna część oznacza " + total + " ÷ " + ratioSum + " = " + unit + " osób.",
                "Pierwsza grupa ma " + firstRatio + " · " + unit + " = " + first + ", a druga " + secondRatio + " · " + unit + " = " + second + "."
        ), answer, "Stosunek dziewcząt do chłopców wynosi 3:5. Razem jest 32 uczniów. Ile jest dziewcząt?");
    }

    private MathHelpSolution ticketSystem(String raw, String text) {
        if (!text.contains("bilet") || !text.contains("normaln") || !text.contains("ulgow")) return null;
        Matcher totalMatcher = TOTAL_TICKETS.matcher(text);
        Matcher normalMatcher = NORMAL_PRICE.matcher(text);
        Matcher reducedMatcher = REDUCED_PRICE.matcher(text);
        Matcher revenueMatcher = REVENUE.matcher(text);
        if (!totalMatcher.find() || !normalMatcher.find() || !reducedMatcher.find() || !revenueMatcher.find()) return null;
        BigDecimal total = decimal(totalMatcher.group(1));
        BigDecimal normalPrice = decimal(normalMatcher.group(1));
        BigDecimal reducedPrice = decimal(reducedMatcher.group(1));
        BigDecimal revenue = decimal(revenueMatcher.group(1));
        BigDecimal difference = normalPrice.subtract(reducedPrice);
        if (difference.signum() == 0) return null;
        BigDecimal normal = revenue.subtract(reducedPrice.multiply(total)).divide(difference, 12, RoundingMode.HALF_UP);
        BigDecimal reduced = total.subtract(normal);
        if (!isWholeNonNegative(normal) || !isWholeNonNegative(reduced)) return null;
        String answer = "normalnych: " + format(normal) + ", ulgowych: " + format(reduced);
        if (text.matches("(?s).*ile(?:\\s+\\p{L}+){0,3}\\s+bilet\\p{L}*\\s+normaln\\p{L}*.*")) answer = format(normal);
        else if (text.matches("(?s).*ile(?:\\s+\\p{L}+){0,3}\\s+bilet\\p{L}*\\s+ulgow\\p{L}*.*")) answer = format(reduced);
        return solution(raw, "UKŁADY ZALEŻNOŚCI", "Bilety dwóch rodzajów", List.of(
                "Oznaczam liczbę biletów normalnych przez n, a ulgowych przez u. Mamy n + u = " + format(total) + ".",
                "Równanie wartości sprzedaży: " + format(normalPrice) + "n + " + format(reducedPrice) + "u = " + format(revenue) + ".",
                "Po podstawieniu u = " + format(total) + " − n otrzymuję n = " + format(normal) + " i u = " + format(reduced) + ".",
                "Sprawdzenie: " + format(normalPrice) + " · " + format(normal) + " + " + format(reducedPrice) + " · " + format(reduced) + " = " + format(revenue) + " zł."
        ), answer, "Sprzedano 30 biletów normalnych i ulgowych. Normalny kosztuje 20 zł, ulgowy 12 zł, a utarg wyniósł 456 zł. Ile sprzedano każdego rodzaju?");
    }

    private MathHelpSolution fractionOfRemainder(String raw, String text) {
        if (!containsAny(text, "pozostałej", "pozostałego", "reszty") || !containsAny(text, "został", "pozostał", "jaka część", "jaką część")) return null;
        Matcher matcher = FRACTION.matcher(text);
        List<Fraction> fractions = new ArrayList<>();
        while (matcher.find() && fractions.size() < 3) fractions.add(new Fraction(new BigInteger(matcher.group(1)), new BigInteger(matcher.group(2))));
        if (fractions.size() != 2) return null;
        Fraction remainingAfterFirst = Fraction.ONE.subtract(fractions.get(0));
        Fraction remaining = remainingAfterFirst.multiply(Fraction.ONE.subtract(fractions.get(1)));
        if (remaining.signum() < 0) return null;
        return solution(raw, "UŁAMKI W ZADANIACH", "Kolejne części pozostałej ilości", List.of(
                "Po pierwszym etapie pozostaje 1 − " + fractions.get(0) + " = " + remainingAfterFirst + " całości.",
                "Drugi ułamek dotyczy pozostałej części, a nie początkowej całości.",
                "Po drugim etapie zostaje " + remainingAfterFirst + " · (1 − " + fractions.get(1) + ") = " + remaining + " całości."
        ), remaining.toString(), "Przeczytano 1/3 książki, a potem 1/4 pozostałej części. Jaka część książki została?");
    }

    private MathHelpSolution arithmeticSequence(String raw, String text) {
        if (!text.contains("ciąg") || !text.contains("arytmetyczn")) return null;
        Matcher firstMatcher = FIRST_TERM.matcher(text);
        Matcher differenceMatcher = DIFFERENCE.matcher(text);
        if (!firstMatcher.find() || !differenceMatcher.find()) return null;
        BigDecimal first = decimal(firstMatcher.group(1)), difference = decimal(differenceMatcher.group(1));
        Matcher sumMatcher = SUM_TERMS.matcher(text);
        if (sumMatcher.find()) {
            String count = sumMatcher.group(1) != null ? sumMatcher.group(1) : sumMatcher.group(2);
            int n = Integer.parseInt(count);
            if (n <= 0 || n > 100_000) return null;
            BigDecimal last = first.add(difference.multiply(BigDecimal.valueOf(n - 1L)));
            BigDecimal sum = BigDecimal.valueOf(n).multiply(first.add(last)).divide(BigDecimal.valueOf(2), 12, RoundingMode.HALF_UP);
            return solution(raw, "CIĄGI", "Suma początkowych wyrazów ciągu arytmetycznego", List.of(
                    "Obliczam " + n + ". wyraz: a" + n + " = " + format(first) + " + " + (n - 1) + " · " + format(difference) + " = " + format(last) + ".",
                    "Stosuję wzór Sₙ = n(a₁ + aₙ) ÷ 2.",
                    "S" + n + " = " + n + " · (" + format(first) + " + " + format(last) + ") ÷ 2 = " + format(sum) + "."
            ), format(sum), "Pierwszy wyraz ciągu arytmetycznego wynosi 4, a różnica jest równa 3. Oblicz sumę pierwszych 12 wyrazów.");
        }
        Matcher nthMatcher = NTH_TERM.matcher(text);
        if (!nthMatcher.find()) return null;
        int n = Integer.parseInt(nthMatcher.group(1));
        if (n <= 0 || n > 1_000_000) return null;
        BigDecimal result = first.add(difference.multiply(BigDecimal.valueOf(n - 1L)));
        return solution(raw, "CIĄGI", "Wyraz ciągu arytmetycznego", List.of(
                "Korzystam ze wzoru aₙ = a₁ + (n − 1)r.",
                "Podstawiam: a" + n + " = " + format(first) + " + " + (n - 1) + " · " + format(difference) + ".",
                "Otrzymuję a" + n + " = " + format(result) + "."
        ), format(result), "Pierwszy wyraz ciągu arytmetycznego wynosi 5, a różnica jest równa 3. Oblicz 20. wyraz.");
    }

    private MathHelpSolution coordinateMidpoint(String raw, String text) {
        if (!containsAny(text, "środek odcinka", "współrzędne środka", "punkt środkowy")) return null;
        Matcher matcher = POINT.matcher(text);
        List<BigDecimal[]> points = new ArrayList<>();
        while (matcher.find() && points.size() < 2) points.add(new BigDecimal[]{decimal(matcher.group(1)), decimal(matcher.group(2))});
        if (points.size() != 2) return null;
        BigDecimal x = points.get(0)[0].add(points.get(1)[0]).divide(BigDecimal.valueOf(2), 12, RoundingMode.HALF_UP);
        BigDecimal y = points.get(0)[1].add(points.get(1)[1]).divide(BigDecimal.valueOf(2), 12, RoundingMode.HALF_UP);
        String answer = "(" + format(x) + ", " + format(y) + ")";
        return solution(raw, "UKŁAD WSPÓŁRZĘDNYCH", "Środek odcinka", List.of(
                "Współrzędna x środka jest średnią współrzędnych x końców: (" + format(points.get(0)[0]) + " + " + format(points.get(1)[0]) + ") ÷ 2 = " + format(x) + ".",
                "Współrzędna y środka: (" + format(points.get(0)[1]) + " + " + format(points.get(1)[1]) + ") ÷ 2 = " + format(y) + ".",
                "Środek odcinka ma współrzędne " + answer + "."
        ), answer, "Wyznacz środek odcinka o końcach A(1, 3) i B(7, 9).");
    }

    private MathHelpSolution similarFigures(String raw, String text) {
        if (!text.contains("podobn") || !text.contains("odpowiada")) return null;
        Matcher matcher = SIMILAR_SIDES.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal first = decimal(matcher.group(1)), corresponding = decimal(matcher.group(2)), other = decimal(matcher.group(3));
        if (first.signum() <= 0 || corresponding.signum() <= 0 || other.signum() <= 0) return null;
        BigDecimal scale = corresponding.divide(first, 12, RoundingMode.HALF_UP);
        BigDecimal result = other.multiply(scale);
        return solution(raw, "PODOBIEŃSTWO FIGUR", "Długość boku figury podobnej", List.of(
                "Obliczam skalę podobieństwa: " + format(corresponding) + " ÷ " + format(first) + " = " + format(scale) + ".",
                "Odpowiadające boki zmieniają się w tej samej skali.",
                format(other) + " · " + format(scale) + " = " + format(result) + "."
        ), format(result), "W dwóch podobnych trójkątach bok 6 cm odpowiada bokowi 9 cm. Inny bok pierwszego trójkąta ma 8 cm. Oblicz odpowiadający bok drugiego.");
    }

    private MathHelpSolution cuboidDiagonal(String raw, String text) {
        if (!text.contains("przekątn") || !text.contains("prostopadłościan")) return null;
        Matcher matcher = CUBOID_EDGES.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal a = decimal(matcher.group(1)).abs(), b = decimal(matcher.group(2)).abs(), c = decimal(matcher.group(3)).abs();
        BigDecimal squared = a.multiply(a).add(b.multiply(b)).add(c.multiply(c));
        String answer = squareRoot(squared);
        return solution(raw, "TWIERDZENIE PITAGORASA W BRYŁACH", "Przekątna prostopadłościanu", List.of(
                "Przekątna prostopadłościanu spełnia wzór d² = a² + b² + c².",
                "d² = " + format(a) + "² + " + format(b) + "² + " + format(c) + "² = " + format(squared) + ".",
                "d = " + answer + "."
        ), answer, "Oblicz przekątną prostopadłościanu o krawędziach 3 cm, 4 cm i 12 cm.");
    }

    private MathHelpSolution inverseProportion(String raw, String text) {
        if (!containsAny(text, "tym samym tempie", "takiej samej wydajności", "tę samą pracę")) return null;
        Matcher matcher = INVERSE_WORK.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal firstCount = decimal(matcher.group(1)), time = decimal(matcher.group(3)), secondCount = decimal(matcher.group(5));
        if (firstCount.signum() <= 0 || time.signum() <= 0 || secondCount.signum() <= 0) return null;
        BigDecimal result = firstCount.multiply(time).divide(secondCount, 12, RoundingMode.HALF_UP);
        String unit = matcher.group(4);
        return solution(raw, "PROPORCJONALNOŚĆ ODWROTNA", "Stała ilość pracy", List.of(
                "Przy tej samej pracy iloczyn liczby wykonawców i czasu jest stały.",
                format(firstCount) + " · " + format(time) + " = " + format(firstCount.multiply(time)) + " roboczodni.",
                "Dzielę przez nową liczbę wykonawców: " + format(firstCount.multiply(time)) + " ÷ " + format(secondCount) + " = " + format(result) + " " + unit + "."
        ), format(result) + " " + unit, "6 robotników wykonuje pracę w 15 dni. Ile dni potrzebuje 10 robotników w tym samym tempie?");
    }

    private MathHelpSolution segmentedAverageSpeed(String raw, String text) {
        if (!containsAny(text, "średnia prędkość", "prędkość średnia", "średnią prędkość")) return null;
        Matcher matcher = TWO_ROUTE_PARTS.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal d1 = decimal(matcher.group(1)), t1 = decimal(matcher.group(2));
        BigDecimal d2 = decimal(matcher.group(3)), t2 = decimal(matcher.group(4));
        BigDecimal totalTime = t1.add(t2);
        if (d1.signum() < 0 || d2.signum() < 0 || totalTime.signum() <= 0) return null;
        BigDecimal totalDistance = d1.add(d2);
        BigDecimal result = totalDistance.divide(totalTime, 12, RoundingMode.HALF_UP);
        return solution(raw, "PRĘDKOŚĆ, DROGA, CZAS", "Średnia prędkość z dwóch etapów", List.of(
                "Dodaję drogi: " + format(d1) + " + " + format(d2) + " = " + format(totalDistance) + " km.",
                "Dodaję czasy: " + format(t1) + " + " + format(t2) + " = " + format(totalTime) + " h.",
                "Średnia prędkość to cała droga podzielona przez cały czas: " + format(totalDistance) + " ÷ " + format(totalTime) + " = " + format(result) + " km/h."
        ), format(result) + " km/h", "Samochód przejechał 60 km w 1 h, a następnie 90 km w 2 h. Oblicz średnią prędkość.");
    }

    private MathHelpSolution weightedAverage(String raw, String text) {
        if (!text.contains("średni")) return null;
        Matcher matcher = WEIGHTED_AVERAGE.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal count1 = decimal(matcher.group(1)), value1 = decimal(matcher.group(2));
        BigDecimal count2 = decimal(matcher.group(3)), value2 = decimal(matcher.group(4));
        BigDecimal count = count1.add(count2);
        if (count.signum() <= 0) return null;
        BigDecimal sum = count1.multiply(value1).add(count2.multiply(value2));
        BigDecimal result = sum.divide(count, 12, RoundingMode.HALF_UP);
        return solution(raw, "STATYSTYKA", "Średnia ważona powtarzających się wyników", List.of(
                "Sumuję wartości z uwzględnieniem liczby wystąpień: " + format(count1) + " · " + format(value1) + " + " + format(count2) + " · " + format(value2) + " = " + format(sum) + ".",
                "Liczba wszystkich wyników to " + format(count1) + " + " + format(count2) + " = " + format(count) + ".",
                "Średnia wynosi " + format(sum) + " ÷ " + format(count) + " = " + format(result) + "."
        ), format(result), "Uczeń otrzymał 3 oceny równe 4 i 2 oceny równe 5. Oblicz średnią.");
    }

    private static Integer requestedGroup(String text, String firstName, String secondName, int first, int second) {
        int question = text.lastIndexOf("ile");
        if (question < 0) return null;
        String ending = text.substring(question);
        if (ending.contains(stem(firstName))) return first;
        if (ending.contains(stem(secondName))) return second;
        return null;
    }

    private static Fraction coefficient(String value) {
        if (value == null || value.isBlank()) return Fraction.ONE;
        if (value.equals("-")) return Fraction.MINUS_ONE;
        return Fraction.decimal(value);
    }

    private static Fraction signed(String sign, String value) {
        Fraction number = Fraction.decimal(value);
        return "-".equals(sign) ? number.negate() : number;
    }

    private static String reverse(String relation) {
        return switch (relation) { case "<" -> ">"; case ">" -> "<"; case "<=" -> ">="; default -> "<="; };
    }

    private static String normalizeRelation(String relation) {
        return relation.replace("≤", "<=").replace("≥", ">=");
    }

    private static String squareRoot(BigDecimal value) {
        BigDecimal root = BigDecimal.valueOf(Math.sqrt(value.doubleValue())).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros();
        if (root.multiply(root).compareTo(value.stripTrailingZeros()) == 0) return format(root);
        return "√" + format(value);
    }

    private static boolean isWholeNonNegative(BigDecimal value) {
        return value.signum() >= 0 && value.stripTrailingZeros().scale() <= 0;
    }

    private static String displayOperator(String operator) {
        return switch (operator) { case "*", "×" -> "·"; case ":", "÷" -> ":"; default -> operator; };
    }

    private static String stem(String word) { return word.substring(0, Math.min(5, word.length())); }
    private static boolean containsAny(String text, String... values) { for (String value : values) if (text.contains(value)) return true; return false; }
    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String normalize(String value) { return value.toLowerCase(Locale.ROOT).replace('−', '-').replace('×', '*').replace('·', '*').replace('÷', ':').replaceAll("\\s+", " ").trim(); }
    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) {
        return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true);
    }

    private record Fraction(BigInteger numerator, BigInteger denominator) {
        static final Fraction ZERO = new Fraction(BigInteger.ZERO, BigInteger.ONE);
        static final Fraction ONE = new Fraction(BigInteger.ONE, BigInteger.ONE);
        static final Fraction MINUS_ONE = new Fraction(BigInteger.ONE.negate(), BigInteger.ONE);

        Fraction {
            if (denominator.signum() == 0) throw new ArithmeticException("Mianownik nie może być zerem.");
            if (denominator.signum() < 0) { numerator = numerator.negate(); denominator = denominator.negate(); }
            BigInteger gcd = numerator.gcd(denominator);
            numerator = numerator.divide(gcd);
            denominator = denominator.divide(gcd);
        }

        static Fraction decimal(String value) {
            BigDecimal decimal = new BigDecimal(value.replace(',', '.'));
            return new Fraction(decimal.unscaledValue(), BigInteger.TEN.pow(Math.max(0, decimal.scale())));
        }

        static Fraction mixed(String whole, String numerator, String denominator) {
            BigInteger w = new BigInteger(whole), n = new BigInteger(numerator), d = new BigInteger(denominator);
            return new Fraction(w.multiply(d).add(n), d);
        }

        Fraction add(Fraction other) { return new Fraction(numerator.multiply(other.denominator).add(other.numerator.multiply(denominator)), denominator.multiply(other.denominator)); }
        Fraction subtract(Fraction other) { return new Fraction(numerator.multiply(other.denominator).subtract(other.numerator.multiply(denominator)), denominator.multiply(other.denominator)); }
        Fraction multiply(Fraction other) { return new Fraction(numerator.multiply(other.numerator), denominator.multiply(other.denominator)); }
        Fraction divide(Fraction other) { if (other.numerator.signum() == 0) throw new ArithmeticException("Dzielenie przez zero."); return new Fraction(numerator.multiply(other.denominator), denominator.multiply(other.numerator)); }
        Fraction negate() { return new Fraction(numerator.negate(), denominator); }
        Fraction abs() { return signum() < 0 ? negate() : this; }
        boolean isZero() { return numerator.signum() == 0; }
        boolean isImproper() { return numerator.abs().compareTo(denominator) >= 0 && !denominator.equals(BigInteger.ONE); }
        int signum() { return numerator.signum(); }
        String asMixed() {
            BigInteger[] division = numerator.divideAndRemainder(denominator);
            if (division[1].signum() == 0) return division[0].toString();
            if (division[0].signum() == 0) return toString();
            return division[0] + " " + division[1].abs() + "/" + denominator;
        }
        @Override public String toString() { return denominator.equals(BigInteger.ONE) ? numerator.toString() : numerator + "/" + denominator; }
    }
}
