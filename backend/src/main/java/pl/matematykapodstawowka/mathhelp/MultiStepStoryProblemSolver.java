package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Wieloetapowe zadania tekstowe o grupach, porównaniach, wieku i zależnościach. */
final class MultiStepStoryProblemSolver {
    private static final String N = "-?\\d+(?:[.,]\\d+)?";
    private static final Pattern NUMBER = Pattern.compile(N);
    private static final Pattern GROUP_EXTRA = Pattern.compile(
            "(\\d+)\\s+(?:paczk|pudeł|kosz|rzęd|półk|drużyn|klas)\\p{L}*\\s+(?:ma\\p{L}*\\s+|zawiera\\p{L}*\\s+)?po\\s+(\\d+)\\s+\\p{L}+.*?(?:i|oraz|dodatkowo|a\\s+dodatkowo)\\s+(\\d+)\\s+(?:pojedyncz\\p{L}*\\s+)?\\p{L}+.*?(?:ile|oblicz).*?(?:razem|łącznie|wszystk)");
    private static final Pattern GROUP_REMOVED = Pattern.compile(
            "(\\d+)\\s+(?:paczk|pudeł|kosz|rzęd|półk|drużyn|klas)\\p{L}*\\s+(?:jest\\s+|są\\s+|ma\\p{L}*\\s+|zawiera\\p{L}*\\s+)?po\\s+(\\d+)\\s+\\p{L}+.*?(?:oddano|sprzedano|zużyto|rozdano|zabrano|ubyło)[^\\d]*(\\d+).*?(?:ile.*?(?:zostało|pozostało)|ile\\s+jest\\s+teraz)");
    private static final Pattern AGE_OFFSET = Pattern.compile(
            "(\\p{L}+)\\s+ma\\s+(" + N + ")\\s+lat.*?(?:a\\s+)?(\\p{L}+)\\s+jest(?:\\s+od\\s+\\p{L}+)?\\s+o\\s+(" + N + ")\\s+lat\\p{L}*\\s+(starsz\\p{L}*|młodsz\\p{L}*).*?ile\\s+lat\\s+ma\\s+(\\p{L}+)");
    private static final Pattern AGE_SUM_DIFFERENCE = Pattern.compile(
            "(\\p{L}+)\\s+i\\s+(\\p{L}+)\\s+mają\\s+razem\\s+(" + N + ")\\s+lat.*?(\\p{L}+)\\s+jest\\s+o\\s+(" + N + ")\\s+lat\\p{L}*\\s+starsz\\p{L}*\\s+od\\s+(\\p{L}+).*?ile\\s+lat\\s+ma\\s+(\\p{L}+)");
    private static final Pattern NUMBER_AND_MULTIPLE = Pattern.compile(
            "(?:suma\\s+)?(?:pewn\\p{L}*\\s+)?liczb\\p{L}*\\s+(?:i|oraz)\\s+(?:jej\\s+)?(dwu|trzy|cztero|pięcio|sześcio|siedmio|ośmio|dziewięcio|dziesięcio|\\d+)krotnoś\\p{L}*\\s+(?:wynosi|daje|to)\\s+(" + N + ")");
    private static final Pattern RECT_DIFFERENCE = Pattern.compile("o\\s+(" + N + ")\\s*(?:cm|m|mm)?\\s+dłuższ\\p{L}*\\s+od\\s+drugi\\p{L}*");
    private static final Pattern RECT_PERIMETER = Pattern.compile("obwód\\p{L}*[^\\d]*(" + N + ")\\s*(cm|m|mm)?");
    private static final Pattern TOTAL_FOR_MULTIPLE_GROUPS = Pattern.compile(
            "(?:przyszł\\p{L}*|był\\p{L}*|jest|są|liczy\\p{L}*|razem(?:\\s+(?:jest|był\\p{L}*))?|łącznie(?:\\s+(?:jest|był\\p{L}*))?)[^\\d]{0,20}(" + N + ")\\s+\\p{L}+");
    private static final Pattern FACTOR_BEFORE_GROUPS = Pattern.compile(
            "(" + N + ")\\s+razy\\s+(?:więcej|tyle)\\s+([\\p{L}-]+)\\s+(?:niż|co)\\s+([\\p{L}-]+)");
    private static final Pattern GROUP_BEFORE_FACTOR = Pattern.compile(
            "([\\p{L}-]+)\\s+(?:jest|był\\p{L}*|są)\\s+(" + N + ")\\s+razy\\s+(?:więcej\\s+niż|tyle\\s+co)\\s+([\\p{L}-]+)");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = groupedStories(raw, text);
        if (result != null) return result;
        result = remainingAfterExpenses(raw, text);
        if (result != null) return result;
        result = totalSplitByMultiple(raw, text);
        if (result != null) return result;
        result = ages(raw, text);
        if (result != null) return result;
        result = rectangleFromStory(raw, text);
        if (result != null) return result;
        result = numberRelation(raw, text);
        if (result != null) return result;
        return comparisons(raw, text);
    }

    private MathHelpSolution groupedStories(String raw, String text) {
        Matcher matcher = GROUP_EXTRA.matcher(text);
        if (matcher.find()) {
            BigDecimal groups = decimal(matcher.group(1));
            BigDecimal perGroup = decimal(matcher.group(2));
            BigDecimal extra = decimal(matcher.group(3));
            BigDecimal grouped = groups.multiply(perGroup);
            BigDecimal result = grouped.add(extra);
            return solution(raw, "ZADANIA WIELOETAPOWE", "Równe grupy i dodatkowe elementy", List.of(
                    "Najpierw liczę elementy w równych grupach: " + format(groups) + " · " + format(perGroup) + " = " + format(grouped) + ".",
                    "Dodaję " + format(extra) + " elementów znajdujących się osobno.",
                    format(grouped) + " + " + format(extra) + " = " + format(result) + "."
            ), format(result), "4 paczki mają po 7 ciastek i 5 ciastek jest osobno. Ile jest razem?");
        }
        matcher = GROUP_REMOVED.matcher(text);
        if (matcher.find()) {
            BigDecimal groups = decimal(matcher.group(1));
            BigDecimal perGroup = decimal(matcher.group(2));
            BigDecimal removed = decimal(matcher.group(3));
            BigDecimal initial = groups.multiply(perGroup);
            BigDecimal result = initial.subtract(removed);
            if (result.signum() < 0) return null;
            return solution(raw, "ZADANIA WIELOETAPOWE", "Równe grupy i zmniejszenie liczby", List.of(
                    "Na początku jest " + format(groups) + " · " + format(perGroup) + " = " + format(initial) + " elementów.",
                    "Następnie ubywa " + format(removed) + " elementów.",
                    format(initial) + " − " + format(removed) + " = " + format(result) + "."
            ), format(result), "W 6 pudełkach jest po 8 kredek. Rozdano 11. Ile zostało?");
        }
        return null;
    }

    private MathHelpSolution remainingAfterExpenses(String raw, String text) {
        if (!(text.contains("ile") && containsAny(text, "zostało", "pozostało", "ma teraz"))
                || !containsAny(text, "wydał", "wydała", "kupił", "kupiła", "zapłacił", "zapłaciła")) return null;
        if (!containsAny(text, "miał", "miała", "posiadał", "posiadała", "dostał", "dostała")) return null;
        List<BigDecimal> values = numbers(beforeOptions(text));
        if (values.size() != 3) return null;
        BigDecimal result = values.get(0).subtract(values.get(1)).subtract(values.get(2));
        if (result.signum() < 0) return null;
        return solution(raw, "ZADANIA WIELOETAPOWE", "Dwa kolejne wydatki", List.of(
                "Kwota początkowa to " + format(values.get(0)) + ".",
                "Łączne wydatki: " + format(values.get(1)) + " + " + format(values.get(2)) + " = " + format(values.get(1).add(values.get(2))) + ".",
                "Pozostało: " + format(values.get(0)) + " − " + format(values.get(1)) + " − " + format(values.get(2)) + " = " + format(result) + "."
        ), format(result), "Kasia miała 80 zł. Wydała 24 zł i 17 zł. Ile jej zostało?");
    }

    private MathHelpSolution totalSplitByMultiple(String raw, String text) {
        Matcher totalMatcher = TOTAL_FOR_MULTIPLE_GROUPS.matcher(beforeOptions(text));
        if (!totalMatcher.find()) return null;

        BigDecimal factor;
        String largerGroup;
        String smallerGroup;
        Matcher factorFirst = FACTOR_BEFORE_GROUPS.matcher(text);
        if (factorFirst.find()) {
            factor = decimal(factorFirst.group(1));
            largerGroup = factorFirst.group(2);
            smallerGroup = factorFirst.group(3);
        } else {
            Matcher groupFirst = GROUP_BEFORE_FACTOR.matcher(text);
            if (!groupFirst.find()) return null;
            largerGroup = groupFirst.group(1);
            factor = decimal(groupFirst.group(2));
            smallerGroup = groupFirst.group(3);
        }

        BigDecimal total = decimal(totalMatcher.group(1));
        if (!whole(total) || !whole(factor) || total.signum() <= 0 || factor.compareTo(BigDecimal.ONE) < 0) return null;
        BigDecimal parts = factor.add(BigDecimal.ONE);
        BigDecimal smaller = total.divide(parts, 10, RoundingMode.HALF_UP);
        if (!whole(smaller)) return null;
        BigDecimal larger = smaller.multiply(factor);
        String answer = format(larger) + " " + largerGroup + " i " + format(smaller) + " " + smallerGroup;

        return solution(raw, "ZADANIA TEKSTOWE I RÓWNANIA", "Podział całości według relacji „razy tyle”", List.of(
                "Mniejszą grupę (" + smallerGroup + ") oznaczam przez x. " + capitalize(largerGroup) + " jest " + format(factor) + " razy tyle, czyli " + format(factor) + "x.",
                "Razem: x + " + format(factor) + "x = " + format(total) + ", więc " + format(parts) + "x = " + format(total) + ".",
                capitalize(smallerGroup) + ": " + format(total) + " ÷ " + format(parts) + " = " + format(smaller) + ". " + capitalize(largerGroup) + ": " + format(factor) + " · " + format(smaller) + " = " + format(larger) + ".",
                "Sprawdzenie: " + format(larger) + " + " + format(smaller) + " = " + format(total) + "."
        ), answer, "Na spotkaniu są 24 osoby. Dziewcząt jest 2 razy więcej niż chłopców. Ile jest dziewcząt, a ilu chłopców?");
    }
    private MathHelpSolution ages(String raw, String text) {
        Matcher matcher = AGE_SUM_DIFFERENCE.matcher(text);
        if (matcher.find()) {
            BigDecimal sum = decimal(matcher.group(3));
            BigDecimal difference = decimal(matcher.group(5));
            BigDecimal younger = sum.subtract(difference).divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP);
            BigDecimal older = younger.add(difference);
            if (younger.signum() < 0 || !whole(younger)) return null;
            String requested = matcher.group(7);
            BigDecimal result;
            if (sameName(requested, matcher.group(4))) result = older;
            else if (sameName(requested, matcher.group(6))) result = younger;
            else return null;
            return solution(raw, "ZADANIA O WIEKU", "Suma wieku i różnica", List.of(
                    "Młodsza osoba ma x lat, a starsza x + " + format(difference) + ".",
                    "x + (x + " + format(difference) + ") = " + format(sum) + ", więc 2x = " + format(sum.subtract(difference)) + ".",
                    "Młodsza osoba ma " + format(younger) + " lat, a starsza " + format(older) + " lat."
            ), format(result) + " lat", "Ola i Jan mają razem 30 lat. Ola jest o 4 lata starsza. Ile lat ma każde z nich?");
        }
        matcher = AGE_OFFSET.matcher(text);
        if (!matcher.find() || !sameName(matcher.group(3), matcher.group(6))) return null;
        BigDecimal base = decimal(matcher.group(2));
        BigDecimal difference = decimal(matcher.group(4));
        boolean older = matcher.group(5).startsWith("starsz");
        BigDecimal result = older ? base.add(difference) : base.subtract(difference);
        if (result.signum() < 0) return null;
        return solution(raw, "ZADANIA O WIEKU", "Wiek starszej lub młodszej osoby", List.of(
                "Wiek pierwszej osoby to " + format(base) + " lat.",
                older ? "Druga osoba jest starsza, więc dodaję różnicę wieku." : "Druga osoba jest młodsza, więc odejmuję różnicę wieku.",
                format(base) + (older ? " + " : " − ") + format(difference) + " = " + format(result) + " lat."
        ), format(result) + " lat", "Ola ma 11 lat, a Jan jest od niej o 3 lata starszy. Ile lat ma Jan?");
    }

    private MathHelpSolution rectangleFromStory(String raw, String text) {
        if (!text.contains("prostokąt")) return null;
        Matcher differenceMatcher = RECT_DIFFERENCE.matcher(text);
        Matcher perimeterMatcher = RECT_PERIMETER.matcher(text);
        if (!differenceMatcher.find() || !perimeterMatcher.find()) return null;
        BigDecimal difference = decimal(differenceMatcher.group(1));
        BigDecimal perimeter = decimal(perimeterMatcher.group(1));
        BigDecimal halfPerimeter = perimeter.divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP);
        BigDecimal shorter = halfPerimeter.subtract(difference).divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP);
        BigDecimal longer = shorter.add(difference);
        if (shorter.signum() <= 0) return null;
        String unit = perimeterMatcher.group(2) == null ? "" : " " + perimeterMatcher.group(2);
        String answer;
        if (text.matches(".*(?:krótsz\\p{L}*|mniejsz\\p{L}*)\\s+bok.*")) answer = format(shorter) + unit;
        else if (text.matches(".*(?:dłuższ\\p{L}*|większ\\p{L}*)\\s+bok.*")) answer = format(longer) + unit;
        else answer = format(shorter) + unit + " i " + format(longer) + unit;
        return solution(raw, "ZADANIA TEKSTOWE I RÓWNANIA", "Boki prostokąta z obwodu i różnicy", List.of(
                "Krótszy bok oznaczam przez x, a dłuższy przez x + " + format(difference) + ".",
                "Połowa obwodu jest sumą sąsiednich boków: x + (x + " + format(difference) + ") = " + format(halfPerimeter) + ".",
                "Boki mają długości " + format(shorter) + unit + " oraz " + format(longer) + unit + "."
        ), answer, "Jeden bok prostokąta jest o 4 cm dłuższy od drugiego, a obwód wynosi 32 cm. Oblicz boki.");
    }

    private MathHelpSolution numberRelation(String raw, String text) {
        Matcher matcher = NUMBER_AND_MULTIPLE.matcher(text);
        if (!matcher.find()) return null;
        int factor = factor(matcher.group(1));
        BigDecimal total = decimal(matcher.group(2));
        BigDecimal result = total.divide(BigDecimal.valueOf(factor + 1L), 10, RoundingMode.HALF_UP);
        return solution(raw, "ZADANIA TEKSTOWE I RÓWNANIA", "Liczba i jej wielokrotność", List.of(
                "Szukana liczba to x, a jej " + factor + "-krotność to " + factor + "x.",
                "Układam równanie x + " + factor + "x = " + format(total) + ".",
                (factor + 1) + "x = " + format(total) + ", więc x = " + format(result) + "."
        ), format(result), "Suma liczby i jej trzykrotności wynosi 52. Oblicz tę liczbę.");
    }

    private MathHelpSolution comparisons(String raw, String text) {
        if (text.contains("procent") || text.contains("punkt")) return null;
        List<BigDecimal> values = numbers(beforeOptions(text));
        if (values.size() != 2) return null;
        BigDecimal first = values.get(0), second = values.get(1);
        if (containsAny(text, "o ile więcej", "o ile mniej", "jaka jest różnica", "jaką różnicą")) {
            BigDecimal result = first.subtract(second).abs();
            return solution(raw, "PORÓWNYWANIE W ZADANIACH", "O ile różnią się wielkości", List.of(
                    "Porównuję wartości " + format(first) + " i " + format(second) + ".",
                    "Od większej odejmuję mniejszą.",
                    format(first.max(second)) + " − " + format(first.min(second)) + " = " + format(result) + "."
            ), format(result), "Ola ma 24 naklejki, a Jan 17. O ile więcej ma Ola?");
        }
        if (containsAny(text, "ile razy więcej", "ile razy mniej", "ile razy większ", "ile razy mniejsz")) {
            BigDecimal smaller = first.min(second).abs(), larger = first.max(second).abs();
            if (smaller.signum() == 0) return null;
            BigDecimal result = larger.divide(smaller, 10, RoundingMode.HALF_UP);
            return solution(raw, "PORÓWNYWANIE W ZADANIACH", "Ile razy różnią się wielkości", List.of(
                    "Porównanie ilorazowe oznacza dzielenie większej wartości przez mniejszą.",
                    format(larger) + " ÷ " + format(smaller) + " = " + format(result) + ".",
                    "Większa wartość jest " + format(result) + " razy większa."
            ), format(result), "Na jednej półce są 24 książki, a na drugiej 6. Ile razy więcej jest na pierwszej?");
        }
        return null;
    }

    private static int factor(String value) {
        return switch (value) {
            case "dwu" -> 2; case "trzy" -> 3; case "cztero" -> 4; case "pięcio" -> 5;
            case "sześcio" -> 6; case "siedmio" -> 7; case "ośmio" -> 8; case "dziewięcio" -> 9; case "dziesięcio" -> 10;
            default -> Integer.parseInt(value);
        };
    }

    private static List<BigDecimal> numbers(String text) { Matcher matcher = NUMBER.matcher(text); List<BigDecimal> result = new ArrayList<>(); while (matcher.find()) result.add(decimal(matcher.group())); return result; }
    private static String beforeOptions(String text) { Matcher matcher = Pattern.compile("(?:^|\\s)[a-d]\\)\\s*").matcher(text); return matcher.find() ? text.substring(0, matcher.start()) : text; }
    private static boolean containsAny(String text, String... values) { for (String value : values) if (text.contains(value)) return true; return false; }
    private static boolean whole(BigDecimal value) { return value.stripTrailingZeros().scale() <= 0; }
    private static boolean sameName(String first, String second) {
        int length = Math.min(4, Math.min(first.length(), second.length()));
        return length >= 3 && first.substring(0, length).equals(second.substring(0, length));
    }
    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String capitalize(String value) { return value.isEmpty() ? value : Character.toUpperCase(value.charAt(0)) + value.substring(1); }
    private static String normalize(String value) { return value.toLowerCase(Locale.ROOT).replace('−', '-').replaceAll("\\s+", " ").trim(); }
    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) { return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true); }
}
