package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Rozwiązuje jednoznaczne, typowe zależności z zadań tekstowych klas 1-8. */
final class ElementaryWordProblemSolver {
    private static final String N = "(\\d+(?:[.,]\\d+)?)";
    private static final String ITEM = "(?:sztuk\\p{L}*|przedmiot\\p{L}*|długopis\\p{L}*|ołówk\\p{L}*|zeszyt\\p{L}*|książ\\p{L}*|bilet\\p{L}*|jabł\\p{L}*|cukierk\\p{L}*|pił\\p{L}*|naklejk\\p{L}*)";
    private static final String GROUP = "(?:grup\\p{L}*|pudeł\\p{L}*|kosz\\p{L}*|pac\\p{L}*|rzęd\\p{L}*|klas\\p{L}*)";

    private static final Pattern TOTAL_MONEY = Pattern.compile("(?:za\\s+(?:kwotę|sumę)|łącznie|razem|w\\s+sumie|zapłacił\\p{L}*|wydał\\p{L}*)[^\\d]{0,35}" + N + "\\s*(?:zł|złot\\p{L}*)?");
    private static final Pattern UNIT_MONEY = Pattern.compile("(?:każd\\p{L}*\\s+(?:z\\s+nich\\s+)?|jedna?\\s+\\p{L}+\\s+)?(?:kosztował\\p{L}*|kosztuje|po\\s+cenie)[^\\d]{0,25}" + N + "\\s*(?:zł|złot\\p{L}*)");
    private static final Pattern COUNT = Pattern.compile("(?:kupił\\p{L}*|zamówił\\p{L}*|ma|było|jest)\\s+" + N + "\\s+" + ITEM);
    private static final Pattern TOTAL_ITEMS = Pattern.compile("(?:łącznie|razem|w\\s+sumie|jest|było|ma)\\s+" + N + "\\s+" + ITEM);
    private static final Pattern GROUPS = Pattern.compile(N + "\\s+" + GROUP);
    private static final Pattern PER_GROUP = Pattern.compile("(?:po|w\\s+każd\\p{L}*|każd\\p{L}*\\s+(?:ma|zawiera))\\s*" + N + "\\s+" + ITEM);
    private static final Pattern ADDITIVE = Pattern.compile("(?:ma|miał\\p{L}*|jest|było)[^\\d]{0,30}" + N + ".{0,90}?o\\s+" + N + "\\s+(więcej|mniej)");
    private static final Pattern MULTIPLICATIVE = Pattern.compile("(?:ma|miał\\p{L}*|jest|było)[^\\d]{0,30}" + N + ".{0,90}?" + N + "\\s+razy\\s+(więcej|mniej|tyle)");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = shopping(text);
        if (result != null) return result;
        result = equalGroups(text);
        if (result != null) return result;
        return comparison(text);
    }

    private MathHelpSolution shopping(String text) {
        BigDecimal total = first(TOTAL_MONEY, text);
        BigDecimal unit = first(UNIT_MONEY, text);
        BigDecimal count = first(COUNT, text);

        if (total != null && unit != null && asksCount(text)) {
            if (unit.signum() == 0) return reject("Cena jednej sztuki nie może wynosić 0 zł.");
            BigDecimal result = total.divide(unit, 10, RoundingMode.HALF_UP);
            if (!whole(result)) return reject("Podane ceny nie dają całkowitej liczby sztuk. Sprawdź przepisane kwoty.");
            return answer("Zakupy — liczba sztuk", List.of(
                    "Cała kwota to " + pl(total) + " zł, a jedna sztuka kosztuje " + pl(unit) + " zł.",
                    "Liczbę sztuk obliczam, dzieląc całą kwotę przez cenę jednej sztuki.",
                    pl(total) + " ÷ " + pl(unit) + " = " + pl(result) + "."
            ), result, "Za jednakowe zeszyty zapłacono 36 zł. Jeden kosztował 4,50 zł. Ile ich kupiono?");
        }
        if (total != null && count != null && asksUnitPrice(text)) {
            if (count.signum() == 0) return reject("Liczba sztuk nie może wynosić 0.");
            BigDecimal result = total.divide(count, 10, RoundingMode.HALF_UP);
            return answer("Zakupy — cena jednej sztuki", List.of(
                    "Za " + pl(count) + " sztuk zapłacono " + pl(total) + " zł.",
                    "Cenę jednej sztuki obliczam: " + pl(total) + " ÷ " + pl(count) + ".",
                    "Jedna sztuka kosztuje " + pl(result) + " zł."
            ), result, "Za 8 zeszytów zapłacono 36 zł. Ile kosztował jeden?");
        }
        if (count != null && unit != null && asksTotalPrice(text)) {
            BigDecimal result = count.multiply(unit);
            return answer("Zakupy — koszt łączny", List.of(
                    "Kupiono " + pl(count) + " sztuk, każda po " + pl(unit) + " zł.",
                    "Mnożę liczbę sztuk przez cenę jednej: " + pl(count) + " · " + pl(unit) + ".",
                    "Łącznie trzeba zapłacić " + pl(result) + " zł."
            ), result, "Kupiono 7 długopisów po 3,20 zł. Ile zapłacono?");
        }
        return null;
    }

    private MathHelpSolution equalGroups(String text) {
        BigDecimal total = first(TOTAL_ITEMS, text);
        BigDecimal groups = first(GROUPS, text);
        BigDecimal perGroup = first(PER_GROUP, text);

        if (total != null && perGroup != null && text.matches(".*ile\\s+" + GROUP + ".*")) {
            if (perGroup.signum() == 0) return reject("Wielkość grupy nie może wynosić 0.");
            BigDecimal result = total.divide(perGroup, 10, RoundingMode.HALF_UP);
            if (!whole(result)) return reject("Z podanych liczb nie da się utworzyć pełnych, jednakowych grup.");
            return answer("Równe grupy — liczba grup", List.of(
                    "Jest " + pl(total) + " elementów, po " + pl(perGroup) + " w grupie.",
                    "Dzielę: " + pl(total) + " ÷ " + pl(perGroup) + " = " + pl(result) + ".",
                    "Powstanie " + pl(result) + " grup."
            ), result, "Jest 42 cukierków. Pakujemy je po 6. Ile paczek powstanie?");
        }
        if (total != null && groups != null && text.matches(".*ile\\s+" + ITEM + ".*(?:każd|jedn).*")) {
            if (groups.signum() == 0) return reject("Liczba grup nie może wynosić 0.");
            BigDecimal result = total.divide(groups, 10, RoundingMode.HALF_UP);
            return answer("Równe grupy — elementy w grupie", List.of(
                    "Dzielę " + pl(total) + " elementów na " + pl(groups) + " równych grup.",
                    pl(total) + " ÷ " + pl(groups) + " = " + pl(result) + ".",
                    "W każdej grupie jest " + pl(result) + " elementów."
            ), result, "Rozdzielono 42 cukierki do 7 pudełek po równo. Ile jest w każdym?");
        }
        if (groups != null && perGroup != null && contains(text, "ile łącznie", "ile razem", "ile jest wszystkich")) {
            BigDecimal result = groups.multiply(perGroup);
            return answer("Równe grupy — wszystkie elementy", List.of(
                    "Jest " + pl(groups) + " grup, po " + pl(perGroup) + " elementów.",
                    "Mnożę: " + pl(groups) + " · " + pl(perGroup) + " = " + pl(result) + ".",
                    "Łącznie jest " + pl(result) + " elementów."
            ), result, "W 7 pudełkach jest po 6 cukierków. Ile jest ich razem?");
        }
        return null;
    }

    private MathHelpSolution comparison(String text) {
        Matcher matcher = ADDITIVE.matcher(text);
        if (matcher.find() && asksResult(text)) {
            BigDecimal base = dec(matcher.group(1));
            BigDecimal change = dec(matcher.group(2));
            boolean more = matcher.group(3).equals("więcej");
            BigDecimal result = more ? base.add(change) : base.subtract(change);
            return answer("Porównywanie różnicowe", List.of(
                    "Wartość początkowa to " + pl(base) + ".",
                    "„O " + pl(change) + (more ? " więcej” oznacza dodawanie." : " mniej” oznacza odejmowanie."),
                    pl(base) + (more ? " + " : " − ") + pl(change) + " = " + pl(result) + "."
            ), result, "Ola ma 18 naklejek, a Kasia o 7 więcej. Ile ma Kasia?");
        }
        matcher = MULTIPLICATIVE.matcher(text);
        if (matcher.find() && asksResult(text)) {
            BigDecimal base = dec(matcher.group(1));
            BigDecimal factor = dec(matcher.group(2));
            boolean less = matcher.group(3).equals("mniej");
            if (less && factor.signum() == 0) return reject("Nie można dzielić przez zero.");
            BigDecimal result = less ? base.divide(factor, 10, RoundingMode.HALF_UP) : base.multiply(factor);
            return answer("Porównywanie ilorazowe", List.of(
                    "Wartość początkowa to " + pl(base) + ".",
                    "Wyrażenie „" + pl(factor) + " razy” oznacza " + (less ? "dzielenie" : "mnożenie") + ".",
                    pl(base) + (less ? " ÷ " : " · ") + pl(factor) + " = " + pl(result) + "."
            ), result, "Ola ma 8 naklejek, a Kasia 3 razy tyle. Ile ma Kasia?");
        }
        return null;
    }

    private static boolean asksCount(String t) { return t.contains("ile") && contains(t, "kupił", "kupiła", "zakupił", "zakupiła", "sztuk"); }
    private static boolean asksUnitPrice(String t) { return t.contains("ile") && contains(t, "jeden kosztował", "jedna kosztowała", "cena jednej", "cena jednego"); }
    private static boolean asksTotalPrice(String t) { return t.contains("ile") && contains(t, "zapłaci", "wyda", "kosztują razem", "łączny koszt"); }
    private static boolean asksResult(String t) { return t.contains("ile") || t.contains("oblicz"); }
    private static BigDecimal first(Pattern p, String t) { Matcher m = p.matcher(t); return m.find() ? dec(m.group(1)) : null; }
    private static boolean whole(BigDecimal n) { return n.stripTrailingZeros().scale() <= 0; }
    private static BigDecimal dec(String n) { return new BigDecimal(n.replace(',', '.')); }
    private static String pl(BigDecimal n) { return n.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String normalize(String t) { return t.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim(); }
    private static boolean contains(String t, String... values) { for (String v : values) if (t.contains(v)) return true; return false; }
    private static MathHelpSolution answer(String title, List<String> steps, BigDecimal value, String similar) { return new MathHelpSolution("ZADANIA TEKSTOWE", title, steps, pl(value), similar, true); }
    private static MathHelpSolution reject(String reason) { return new MathHelpSolution("OUT_OF_SCOPE", "Sprawdź dane w zadaniu", List.of(reason), "Nie podam wyniku dla niespójnych danych.", "Przepisz pełną treść zadania.", false); }
}
