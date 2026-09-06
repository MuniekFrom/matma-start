package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Jednoznaczne zadania wieloetapowe spotykane w zbiorach dla klas 6–8. */
final class CollectionChallengeSolver {
    private static final String N = "-?\\d+(?:[.,]\\d+)?";
    private static final Pattern DISTANCE_BETWEEN = Pattern.compile(
            "(?:odległ\\p{L}*|dzieli\\p{L}*)[^\\d]{0,40}(" + N + ")\\s*km");
    private static final Pattern SPEED = Pattern.compile("(" + N + ")\\s*km\\s*/\\s*h");
    private static final Pattern ROUTE_LENGTH = Pattern.compile(
            "(?:trasa|droga|odległość|do\\s+przejechania)[^.!?\\d]{0,45}(" + N + ")\\s*km");
    private static final Pattern TRAVEL_TIME = Pattern.compile(
            "(?:przez|w\\s+ciągu|po)\\s*(" + N + ")\\s*(?:h|godzin\\p{L}*)");
    private static final Pattern COMPOSITE_RECTANGLE = Pattern.compile(
            "prostokąt\\p{L}*.*?(?:wymiar\\p{L}*|bok\\p{L}*)[^\\d]*(" + N + ")\\s*(mm|cm|m).*?(" + N + ")\\s*\\2.*?wycięt\\p{L}*.*?kwadrat\\p{L}*.*?bok\\p{L}*[^\\d]*(" + N + ")\\s*\\2");
    private static final Pattern PERCENT = Pattern.compile("(" + N + ")\\s*%");
    private static final Pattern BASE_AREA = Pattern.compile("pole\\p{L}*\\s+podstaw\\p{L}*[^\\d]*(" + N + ")");
    private static final Pattern HEIGHT = Pattern.compile("wysokoś\\p{L}*[^\\d]*(" + N + ")");
    private static final Pattern VOLUME = Pattern.compile("objętoś\\p{L}*[^\\d]*(" + N + ")");
    private static final Pattern POINT_A = Pattern.compile("(?<!\\p{L})a\\s*=?\\s*\\(\\s*(" + N + ")\\s*[,;]\\s*(" + N + ")\\s*\\)");
    private static final Pattern POINT_S = Pattern.compile("(?<!\\p{L})s\\s*=?\\s*\\(\\s*(" + N + ")\\s*[,;]\\s*(" + N + ")\\s*\\)");
    private static final Pattern CIRCLE_RADII = Pattern.compile(
            "promieni\\p{L}*[^\\d]*(" + N + ").*?(?:i|oraz)[^\\d]*(" + N + ")");
    private static final Pattern CENTERS_DISTANCE = Pattern.compile(
            "odległoś\\p{L}*\\s+(?:między\\s+)?(?:ich\\s+)?środk\\p{L}*[^\\d]*(" + N + ")");
    private static final Pattern DIGIT_LIST = Pattern.compile(
            "cyfr\\p{L}*\\s*[:]?\\s*(\\d(?:\\s*[,;]\\s*\\d){1,12})");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = meetingMotion(raw, text);
        if (result != null) return result;
        result = remainingRoute(raw, text);
        if (result != null) return result;
        result = compositeArea(raw, text);
        if (result != null) return result;
        result = pieChartAngle(raw, text);
        if (result != null) return result;
        result = missingSolidDimension(raw, text);
        if (result != null) return result;
        result = pointReflection(raw, text);
        if (result != null) return result;
        result = circlePosition(raw, text);
        if (result != null) return result;
        return arrangementsWithoutRepetition(raw, text);
    }

    private MathHelpSolution meetingMotion(String raw, String text) {
        if (!containsAny(text, "naprzeciw", "z przeciwnych kierunków")
                || !containsAny(text, "spotk", "miną się")) return null;
        Matcher distanceMatcher = DISTANCE_BETWEEN.matcher(text);
        if (!distanceMatcher.find()) return null;
        List<BigDecimal> speeds = matches(SPEED, text);
        if (speeds.size() != 2) return null;
        BigDecimal distance = decimal(distanceMatcher.group(1));
        BigDecimal combined = speeds.get(0).add(speeds.get(1));
        if (distance.signum() <= 0 || speeds.stream().anyMatch(value -> value.signum() <= 0)) return null;
        BigDecimal time = distance.divide(combined, 12, RoundingMode.HALF_UP);
        return solution(raw, "ZADANIA O RUCHU", "Spotkanie pojazdów jadących naprzeciw siebie", List.of(
                "Pojazdy zbliżają się z łączną prędkością " + format(speeds.get(0)) + " + " + format(speeds.get(1)) + " = " + format(combined) + " km/h.",
                "Czas do spotkania to odległość podzielona przez prędkość zbliżania.",
                "t = " + format(distance) + " ÷ " + format(combined) + " = " + format(time) + " h.",
                "Sprawdzenie: " + format(combined) + " · " + format(time) + " = " + format(distance) + " km."
        ), format(time) + " h", "Dwa auta są oddalone o 360 km i jadą naprzeciw siebie z prędkościami 70 km/h i 50 km/h. Po ilu godzinach się spotkają?");
    }

    private MathHelpSolution remainingRoute(String raw, String text) {
        if (!containsAny(text, "ile zostało", "pozostał", "pozostało", "reszta trasy")) return null;
        Matcher routeMatcher = ROUTE_LENGTH.matcher(text);
        Matcher timeMatcher = TRAVEL_TIME.matcher(text);
        List<BigDecimal> speeds = matches(SPEED, text);
        if (!routeMatcher.find() || !timeMatcher.find() || speeds.size() != 1) return null;
        BigDecimal route = decimal(routeMatcher.group(1));
        BigDecimal time = decimal(timeMatcher.group(1));
        BigDecimal covered = speeds.getFirst().multiply(time);
        BigDecimal remaining = route.subtract(covered);
        if (route.signum() <= 0 || time.signum() < 0 || speeds.getFirst().signum() < 0 || remaining.signum() < 0) return null;
        return solution(raw, "ZADANIA O RUCHU", "Pozostała część trasy", List.of(
                "Obliczam przebytą drogę: s = v · t.",
                "s = " + format(speeds.getFirst()) + " · " + format(time) + " = " + format(covered) + " km.",
                "Od całej trasy odejmuję przebytą drogę: " + format(route) + " − " + format(covered) + " = " + format(remaining) + " km."
        ), format(remaining) + " km", "Trasa ma 420 km. Po 3 godzinach jazdy z prędkością 90 km/h ile kilometrów zostało?");
    }

    private MathHelpSolution compositeArea(String raw, String text) {
        if (!text.contains("pole") || !containsAny(text, "wycięt", "usunięt")) return null;
        Matcher matcher = COMPOSITE_RECTANGLE.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal a = decimal(matcher.group(1)).abs();
        BigDecimal b = decimal(matcher.group(3)).abs();
        BigDecimal cut = decimal(matcher.group(4)).abs();
        BigDecimal whole = a.multiply(b);
        BigDecimal removed = cut.multiply(cut);
        BigDecimal result = whole.subtract(removed);
        if (a.signum() == 0 || b.signum() == 0 || cut.signum() == 0 || cut.compareTo(a.min(b)) > 0) return null;
        return solution(raw, "POLA FIGUR ZŁOŻONYCH", "Prostokąt z wyciętym kwadratem", List.of(
                "Pole całego prostokąta: " + format(a) + " · " + format(b) + " = " + format(whole) + " " + matcher.group(2) + "².",
                "Pole wyciętego kwadratu: " + format(cut) + "² = " + format(removed) + " " + matcher.group(2) + "².",
                "Pole pozostałej figury: " + format(whole) + " − " + format(removed) + " = " + format(result) + " " + matcher.group(2) + "²."
        ), format(result) + " " + matcher.group(2) + "²", "Z prostokąta 12 cm na 9 cm wycięto kwadrat o boku 4 cm. Oblicz pole pozostałej figury.");
    }

    private MathHelpSolution pieChartAngle(String raw, String text) {
        if (!containsAny(text, "diagram koł", "wykres koł", "kąt środkowy")
                || !containsAny(text, "kąt", "stopni")) return null;
        Matcher matcher = PERCENT.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal percent = decimal(matcher.group(1));
        if (percent.signum() < 0 || percent.compareTo(BigDecimal.valueOf(100)) > 0) return null;
        BigDecimal angle = percent.multiply(BigDecimal.valueOf(360)).divide(BigDecimal.valueOf(100), 12, RoundingMode.HALF_UP);
        return solution(raw, "DIAGRAMY PROCENTOWE", "Kąt wycinka diagramu kołowego", List.of(
                "Pełne koło ma 360°, czyli odpowiada 100%.",
                "Jeden procent koła ma 360° ÷ 100 = 3,6°.",
                "Kąt wycinka: " + format(percent) + " · 3,6° = " + format(angle) + "°."
        ), format(angle) + "°", "Jaki kąt środkowy na diagramie kołowym odpowiada 35%?");
    }

    private MathHelpSolution missingSolidDimension(String raw, String text) {
        boolean prism = text.contains("graniastosłup");
        boolean pyramid = text.contains("ostrosłup");
        if ((!prism && !pyramid) || !text.contains("objętoś")) return null;
        BigDecimal base = first(BASE_AREA, text);
        BigDecimal height = first(HEIGHT, text);
        BigDecimal volume = first(VOLUME, text);
        String question = questionPart(text);
        BigDecimal multiplier = pyramid ? BigDecimal.valueOf(3) : BigDecimal.ONE;
        if (question.contains("wysokoś") && volume != null && base != null && base.signum() > 0) {
            BigDecimal result = volume.multiply(multiplier).divide(base, 12, RoundingMode.HALF_UP);
            String formula = pyramid ? "H = 3V ÷ Pp" : "H = V ÷ Pp";
            return solution(raw, "OBJĘTOŚĆ BRYŁ", "Brakująca wysokość " + (pyramid ? "ostrosłupa" : "graniastosłupa"), List.of(
                    "Przekształcam wzór na objętość: " + formula + ".",
                    "Podstawiam V = " + format(volume) + " oraz Pp = " + format(base) + ".",
                    "H = " + format(volume.multiply(multiplier)) + " ÷ " + format(base) + " = " + format(result) + "."
            ), format(result), "Objętość graniastosłupa wynosi 360 cm³, a pole podstawy 45 cm². Oblicz wysokość.");
        }
        if (question.contains("pole podstaw") && volume != null && height != null && height.signum() > 0) {
            BigDecimal result = volume.multiply(multiplier).divide(height, 12, RoundingMode.HALF_UP);
            String formula = pyramid ? "Pp = 3V ÷ H" : "Pp = V ÷ H";
            return solution(raw, "OBJĘTOŚĆ BRYŁ", "Brakujące pole podstawy " + (pyramid ? "ostrosłupa" : "graniastosłupa"), List.of(
                    "Przekształcam wzór na objętość: " + formula + ".",
                    "Podstawiam V = " + format(volume) + " oraz H = " + format(height) + ".",
                    "Pp = " + format(volume.multiply(multiplier)) + " ÷ " + format(height) + " = " + format(result) + "."
            ), format(result), "Objętość ostrosłupa wynosi 140 cm³, a wysokość 12 cm. Oblicz pole podstawy.");
        }
        return null;
    }

    private MathHelpSolution pointReflection(String raw, String text) {
        if (!containsAny(text, "symetr", "odbi") || !text.contains("względem punktu")) return null;
        Matcher pointA = POINT_A.matcher(text);
        Matcher pointS = POINT_S.matcher(text);
        if (!pointA.find() || !pointS.find()) return null;
        BigDecimal ax = decimal(pointA.group(1)), ay = decimal(pointA.group(2));
        BigDecimal sx = decimal(pointS.group(1)), sy = decimal(pointS.group(2));
        BigDecimal rx = sx.multiply(BigDecimal.valueOf(2)).subtract(ax);
        BigDecimal ry = sy.multiply(BigDecimal.valueOf(2)).subtract(ay);
        String answer = "(" + format(rx) + ", " + format(ry) + ")";
        return solution(raw, "SYMETRIA ŚRODKOWA", "Odbicie punktu względem innego punktu", List.of(
                "Punkt S musi być środkiem odcinka łączącego A z jego obrazem A′.",
                "Liczymy x′ = 2·" + format(sx) + " − " + format(ax) + " = " + format(rx) + ".",
                "Liczymy y′ = 2·" + format(sy) + " − " + format(ay) + " = " + format(ry) + "."
        ), answer, "Odbij punkt A=(5, 1) względem punktu S=(2, 3).");
    }

    private MathHelpSolution circlePosition(String raw, String text) {
        if (!text.contains("okręg") || !containsAny(text, "punktów wspóln", "położenie")) return null;
        Matcher radii = CIRCLE_RADII.matcher(text);
        Matcher distance = CENTERS_DISTANCE.matcher(text);
        if (!radii.find() || !distance.find()) return null;
        BigDecimal r1 = decimal(radii.group(1)).abs(), r2 = decimal(radii.group(2)).abs();
        BigDecimal d = decimal(distance.group(1)).abs();
        if (r1.signum() == 0 || r2.signum() == 0) return null;
        BigDecimal sum = r1.add(r2), difference = r1.subtract(r2).abs();
        String count;
        String relation;
        if (d.signum() == 0 && r1.compareTo(r2) == 0) {
            count = "nieskończenie wiele";
            relation = "okręgi pokrywają się";
        } else if (d.compareTo(sum) == 0) {
            count = "1";
            relation = "okręgi są styczne zewnętrznie";
        } else if (d.compareTo(difference) == 0) {
            count = "1";
            relation = "okręgi są styczne wewnętrznie";
        } else if (d.compareTo(difference) > 0 && d.compareTo(sum) < 0) {
            count = "2";
            relation = "okręgi przecinają się";
        } else {
            count = "0";
            relation = d.compareTo(sum) > 0 ? "okręgi leżą rozłącznie na zewnątrz" : "jeden okrąg leży wewnątrz drugiego";
        }
        String answer = questionPart(text).contains("ile") ? count : relation;
        return solution(raw, "OKRĘGI", "Wzajemne położenie dwóch okręgów", List.of(
                "Obliczam sumę promieni: " + format(r1) + " + " + format(r2) + " = " + format(sum) + ".",
                "Obliczam różnicę promieni: |" + format(r1) + " − " + format(r2) + "| = " + format(difference) + ".",
                "Porównuję odległość środków d = " + format(d) + " z tymi wartościami: " + relation + "."
        ), answer, "Okręgi mają promienie 4 cm i 7 cm, a odległość ich środków wynosi 11 cm. Ile mają punktów wspólnych?");
    }

    private MathHelpSolution arrangementsWithoutRepetition(String raw, String text) {
        if (!text.contains("bez powtórze") || !containsAny(text, "kod", "liczb")) return null;
        Matcher digitsMatcher = DIGIT_LIST.matcher(text);
        if (!digitsMatcher.find()) return null;
        List<Integer> digits = Pattern.compile("\\d").matcher(digitsMatcher.group(1)).results()
                .map(result -> Integer.parseInt(result.group())).distinct().toList();
        int length = requestedLength(text);
        if (length <= 0 || length > digits.size()) return null;
        long count;
        boolean number = text.contains("liczb") && !text.contains("kod");
        if (number && digits.contains(0)) {
            count = (digits.size() - 1L) * permutations(digits.size() - 1, length - 1);
        } else {
            count = permutations(digits.size(), length);
        }
        return solution(raw, "KOMBINATORYKA", "Układy cyfr bez powtórzeń", List.of(
                "Mam " + digits.size() + " dostępnych cyfr i wybieram " + length + " różnych pozycji.",
                number && digits.contains(0)
                        ? "Na pierwszym miejscu liczby nie może być zera, więc mam " + (digits.size() - 1) + " możliwości."
                        : "Na pierwszym miejscu mam " + digits.size() + " możliwości.",
                "Na każdej kolejnej pozycji zostaje o jedną cyfrę mniej; łącznie otrzymuję " + count + " układów."
        ), Long.toString(count), "Ile trzycyfrowych kodów bez powtórzeń można utworzyć z cyfr 1, 2, 3, 4 i 5?");
    }

    private static int requestedLength(String text) {
        if (text.matches("(?s).*\\b(?:2[- ]?cyfrow|dwucyfrow).*")) return 2;
        if (text.matches("(?s).*\\b(?:3[- ]?cyfrow|trzycyfrow).*")) return 3;
        if (text.matches("(?s).*\\b(?:4[- ]?cyfrow|czterocyfrow).*")) return 4;
        Matcher matcher = Pattern.compile("kod\\p{L}*\\s+(?:o\\s+długości\\s+)?(\\d+)").matcher(text);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
    }

    private static long permutations(int available, int places) {
        long result = 1;
        for (int i = 0; i < places; i++) result *= available - i;
        return result;
    }

    private static BigDecimal first(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? decimal(matcher.group(1)) : null;
    }

    private static List<BigDecimal> matches(Pattern pattern, String text) {
        List<BigDecimal> result = new ArrayList<>();
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) result.add(decimal(matcher.group(1)));
        return result;
    }

    private static String questionPart(String text) {
        int questionMark = text.lastIndexOf('?');
        String withoutMark = questionMark >= 0 ? text.substring(0, questionMark) : text;
        int start = Math.max(Math.max(withoutMark.lastIndexOf("oblicz"), withoutMark.lastIndexOf("wyznacz")), withoutMark.lastIndexOf("ile"));
        return start >= 0 ? withoutMark.substring(start) : withoutMark;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT)
                .replace('−', '-').replace('×', '·').replaceAll("\\s+", " ").trim();
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value.replace(',', '.'));
    }

    private static String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private static boolean containsAny(String text, String... fragments) {
        for (String fragment : fragments) if (text.contains(fragment)) return true;
        return false;
    }

    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) {
        return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true);
    }
}
