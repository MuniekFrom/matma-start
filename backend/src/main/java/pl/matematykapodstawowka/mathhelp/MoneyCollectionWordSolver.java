package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Zadania o sumowaniu monet i banknotów oraz sprawdzaniu, czy wystarczy na zakup. */
final class MoneyCollectionWordSolver {
    private static final String N = "\\d+(?:[.,]\\d+)?";
    private static final String CURRENCY = "(?:zł(?:ot\\p{L}*)?|gr(?:osz\\p{L}*)?)";
    private static final Pattern MONEY_GROUP = Pattern.compile(
            "(" + N + ")\\s+(?:monet\\p{L}*|banknot\\p{L}*)\\s+po\\s+(" + N + ")\\s*(" + CURRENCY + ")");
    private static final Pattern PRICE = Pattern.compile(
            "(?:kosztuj\\p{L}*|cena\\s+(?:wynosi|to)|za\\s+cenę)[^\\d]{0,35}(" + N + ")\\s*(" + CURRENCY + ")");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        List<MoneyGroup> groups = groups(text);
        if (groups.isEmpty()) return null;

        BigDecimal total = groups.stream()
                .map(group -> group.count.multiply(group.valueInZloty))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Matcher priceMatcher = PRICE.matcher(text);
        BigDecimal price = priceMatcher.find() ? inZloty(priceMatcher.group(1), priceMatcher.group(2)) : null;

        if (price == null && asksTotal(text)) {
            List<String> steps = groupSteps(groups);
            steps.add("Dodaję wartości wszystkich monet i banknotów. Razem jest " + money(total) + ".");
            return solution(raw, "Ile jest pieniędzy", steps,
                    "Razem ma " + money(total) + ".",
                    "Ola ma 3 monety po 2 zł i 4 monety po 50 gr. Ile ma razem pieniędzy?");
        }
        if (price == null || !asksAboutPurchase(text)) return null;

        BigDecimal difference = total.subtract(price);
        List<String> steps = groupSteps(groups);
        steps.add("Razem ma " + money(total) + ".");
        steps.add("Cena zakupu to " + money(price) + ". Porównuję " + money(total) + " i " + money(price) + ".");

        if (asksMissing(text)) {
            if (difference.signum() < 0) {
                BigDecimal missing = difference.abs();
                steps.add("Brakująca kwota: " + money(price) + " − " + money(total) + " = " + money(missing) + ".");
                return solution(raw, "Ile pieniędzy brakuje", steps, "Brakuje " + money(missing) + ".", similar());
            }
            steps.add("Pieniędzy wystarczy, więc niczego nie brakuje.");
            return solution(raw, "Ile pieniędzy brakuje", steps, "Nie brakuje pieniędzy.", similar());
        }

        if (asksRemaining(text)) {
            if (difference.signum() < 0) {
                BigDecimal missing = difference.abs();
                steps.add("Pieniędzy jest za mało: brakuje " + money(missing) + ".");
                return solution(raw, "Pieniądze po zakupie", steps,
                        "Nie może kupić tego produktu — brakuje " + money(missing) + ".", similar());
            }
            steps.add("Po zakupie zostanie: " + money(total) + " − " + money(price) + " = " + money(difference) + ".");
            return solution(raw, "Pieniądze po zakupie", steps, "Zostanie " + money(difference) + ".", similar());
        }

        if (difference.signum() < 0) {
            BigDecimal missing = difference.abs();
            steps.add(money(total) + " < " + money(price) + ", więc pieniędzy nie wystarczy.");
            steps.add("Brakuje: " + money(price) + " − " + money(total) + " = " + money(missing) + ".");
            return solution(raw, "Czy wystarczy pieniędzy", steps,
                    "Nie. Ma łącznie " + money(total) + ", więc brakuje " + money(missing) + ".", similar());
        }

        steps.add(money(total) + " ≥ " + money(price) + ", więc pieniędzy wystarczy.");
        if (difference.signum() == 0) {
            return solution(raw, "Czy wystarczy pieniędzy", steps,
                    "Tak. Ma dokładnie " + money(total) + ".", similar());
        }
        steps.add("Po zakupie zostanie: " + money(total) + " − " + money(price) + " = " + money(difference) + ".");
        return solution(raw, "Czy wystarczy pieniędzy", steps,
                "Tak. Ma łącznie " + money(total) + ", a po zakupie zostanie " + money(difference) + ".", similar());
    }

    private static List<MoneyGroup> groups(String text) {
        List<MoneyGroup> result = new ArrayList<>();
        Matcher matcher = MONEY_GROUP.matcher(text);
        while (matcher.find()) {
            BigDecimal count = decimal(matcher.group(1));
            BigDecimal value = inZloty(matcher.group(2), matcher.group(3));
            if (count.signum() > 0 && value.signum() >= 0) {
                result.add(new MoneyGroup(count, value, matcher.group(2) + " " + matcher.group(3)));
            }
        }
        return result;
    }

    private static List<String> groupSteps(List<MoneyGroup> groups) {
        List<String> steps = new ArrayList<>();
        for (MoneyGroup group : groups) {
            BigDecimal value = group.count.multiply(group.valueInZloty);
            steps.add(format(group.count) + " · " + group.originalValue + " = " + money(value) + ".");
        }
        return steps;
    }

    private static boolean asksTotal(String text) {
        return text.contains("ile") && containsAny(text, "pieniędzy", "ma razem", "ma łącznie", "złotych ma", "wartość monet");
    }

    private static boolean asksAboutPurchase(String text) {
        return containsAny(text, "czy wystarczy", "czy starczy", "czy może kupić", "brakuj", "zabrakn", "zostan", "pozostan", "reszt");
    }

    private static boolean asksMissing(String text) {
        return containsAny(text, "brakuj", "zabrakn");
    }

    private static boolean asksRemaining(String text) {
        return containsAny(text, "zostan", "pozostan", "reszt");
    }

    private static BigDecimal inZloty(String value, String unit) {
        BigDecimal amount = decimal(value);
        return unit.startsWith("gr") ? amount.movePointLeft(2) : amount;
    }

    private static String money(BigDecimal value) {
        String formatted = value.stripTrailingZeros().toPlainString().replace('.', ',');
        return formatted + " zł";
    }

    private static String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    private static boolean containsAny(String text, String... values) {
        for (String value : values) if (text.contains(value)) return true;
        return false;
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value.replace(',', '.'));
    }

    private static String similar() {
        return "Kuba ma 2 banknoty po 10 zł i 3 monety po 2 zł. Czy wystarczy mu na grę kosztującą 24 zł?";
    }

    private static MathHelpSolution solution(String raw, String title, List<String> steps, String answer, String similar) {
        return new MathHelpSolution("PIENIĄDZE", title, List.copyOf(steps), SolutionOptionMatcher.attach(raw, answer), similar, true);
    }

    private record MoneyGroup(BigDecimal count, BigDecimal valueInZloty, String originalValue) {}
}