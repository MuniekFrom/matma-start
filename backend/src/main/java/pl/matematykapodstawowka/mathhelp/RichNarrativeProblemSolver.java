package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Each rule reads the requested quantity and accounts for the numeric facts it uses. */
final class RichNarrativeProblemSolver {
    private static final String N = "\\d+(?:[.,]\\d+)?";
    private static final String WORD = "[\\p{L}-]+";
    private static final Pattern NUMBER = Pattern.compile(N);
    private static final Pattern INITIAL = Pattern.compile("\\b(?:ma|był[oa]?|miał[oa]?|znajdowało się)\\s+(" + N + ")\\s+(" + WORD + ")");
    private static final Pattern EVENT = Pattern.compile("\\b(nie\\s+)?(dodano|dołożono|dokupiono|dokupił[oa]?|dostał[oa]?|otrzymał[oa]?|przybyło|"
            + "zwrócono|oddał[oa]?|oddano|zabrano|wydano|wypożyczono|sprzedano|zużyto|zjedzono|zjadł[oa]?|"
            + "wykorzystano|wyjęto|ubyło|wysłano|stracił[oa]?|zniszczono|zgubiono)\\s+(?:od\\s+(?:mamy|taty|babci|dziadka)\\s+)?(" + N + ")(?:\\s+(" + WORD + "))?");
    private static final Pattern TOTAL = Pattern.compile("\\b(?:w\\s+(?:klasie|grupie|zespole|drużynie)\\s+jest|klasa\\s+(?:liczy|ma)|"
            + "(?:łącznie|razem|ogółem)\\s+jest)\\s+(" + N + ")\\s+(" + WORD + ")");
    private static final Pattern DIFFERENCE = Pattern.compile("\\b(" + WORD + ")\\s+jest\\s+o\\s+(" + N + ")\\s+(?:osób\\s+)?(więcej|mniej)\\s+niż\\s+(" + WORD + ")");
    private static final Pattern FRACTION = Pattern.compile("\\b(" + N + ")\\s*/\\s*(" + N + ")\\s+(?:to|stanowią|stanowi)\\s+(" + WORD + ")");
    private static final Pattern PURCHASE = Pattern.compile("(?U)\\b(" + N + ")\\s+(" + WORD + ")\\s+(po|za)\\s+(" + N + ")\\s*zł\\b");
    private static final Pattern PAID = Pattern.compile("(?U)(?:zapłacono\\s+(?:banknotem\\s+)?|banknotem\\s+)(" + N + ")\\s*zł\\b");
    private static final Pattern TRAVEL = Pattern.compile("(?U)(?:przejechał[oa]?|pokonał[oa]?|przebył[oa]?)\\s+(?:drogę\\s+)?(" + N + ")\\s*km\\s+w\\s+(?:czasie\\s+)?(" + N + ")\\s*(?:godzin[ayę]?|godz\\.?|h)(?!\\p{L})(?:\\s*(?:i\\s*)?(" + N + ")\\s*min(?:ut[ay]?)?\\.?(?!\\p{L}))?");
    private static final Pattern ASK = Pattern.compile("(?U)\\b(?:ile|ilu|jaką|jaka|czy|oblicz|z jaką)\\b");
    private static final Pattern OPTIONS = Pattern.compile("(?:^|\\s)[a-d]\\)\\s*");
    private static final Pattern COLOR = Pattern.compile("(?:czerwon|niebiesk|zielon|żółt|biał|czarn|pomarańczow|fioletow)\\p{L}*");

    MathHelpSolution solve(String raw) {
        MathHelpSolution result = solvePriority(raw);
        return result != null ? result : distanceAndTime(raw, split(raw));
    }

    /** These bounded narrative rules must precede generic two-number arithmetic. */
    MathHelpSolution solvePriority(String raw) {
        Text text = split(raw);
        MathHelpSolution r = fractionOfGroup(raw, text);
        if (r != null) return r;
        r = twoGroups(raw, text);
        if (r != null) return r;
        r = purchases(raw, text);
        if (r != null) return r;
        r = inventory(raw, text);
        if (r != null) return r;
        r = categories(raw, text);
        if (r != null) return r;
        if (text.facts.matches("(?U).*\\b(?:godzin[ayę]?|godz\\.?|h)\\s+(?:i\\s*)?\\d+\\s*min.*")) return distanceAndTime(raw, text);
        return null;
    }

    private MathHelpSolution inventory(String raw, Text text) {
        Matcher initial = INITIAL.matcher(text.facts);
        if (!initial.find() || !countable(initial.group(2))) return null;
        String noun = MathNouns.key(initial.group(2));
        String requested = requestedNoun(text.question);
        Matcher events = EVENT.matcher(text.facts);
        List<Event> changes = new ArrayList<>();
        List<Range> covered = new ArrayList<>();
        covered.add(new Range(initial.start(), initial.end()));
        while (events.find()) {
            if (events.start() < initial.end()) continue;
            String suffix = events.group(4);
            String item = suffix == null || suffix.matches("i|a|oraz|ale|potem") ? noun : MathNouns.key(suffix);
            if (!countable(item)) return rejected("Nie udało się określić, jakich przedmiotów dotyczy zmiana.");
            changes.add(new Event(events.group(2), decimal(events.group(3)), item, events.group(1) != null));
            covered.add(new Range(events.start(), events.end()));
            String before = text.facts.substring(initial.end(), events.start());
            Matcher actor = Pattern.compile("(?:^|[.!?])\\s*(\\p{L}+)\\s*$").matcher(before);
            if (actor.find() && !actor.group(1).matches("nie|i|a|oraz|ale|potem") && !text.facts.substring(0, initial.start()).contains(actor.group(1))) {
                return rejected("Zmiany dotyczą różnych osób. Doprecyzuj, ile rzeczy ma każda z nich.");
            }
        }
        if (changes.isEmpty()) return null;
        if (unaccountedNumbers(text.facts, covered)) return rejected("Nie udało się przypisać wszystkich zmian do rzeczy w zadaniu.");
        if (!requested.isEmpty() && !MathNouns.same(requested, noun)) return rejected("Brakuje danych o liczbie " + requested + ".");
        boolean asksEvent = text.question.contains("wypożyczono") || text.question.contains("zwrócono");
        if (!asksEvent && !simpleInventoryQuestion(text.question, noun)) return rejected("Doprecyzuj, o którą liczbę " + noun + " pytasz.");
        // Existing terse single-change answers remain compatible, after checking their meaning.
        boolean simple = changes.size() == 1 && !changes.getFirst().negated
                && changes.getFirst().noun.equals(noun) && requested.isEmpty() && !asksEvent;

        BigDecimal initialValue = decimal(initial.group(1)), value = initialValue, added = BigDecimal.ZERO, removed = BigDecimal.ZERO;
        if (!count(initialValue)) return rejected("Liczba przedmiotów musi być nieujemną liczbą całkowitą.");
        List<String> steps = new ArrayList<>(List.of("Na początku było " + format(value) + " " + noun + "."));
        BigDecimal eventTotal = BigDecimal.ZERO;
        for (Event change : changes) {
            if (!count(change.value)) return rejected("Zmiana liczby przedmiotów musi być nieujemną liczbą całkowitą.");
            if (change.negated) {
                steps.add("„Nie " + change.verb + "” oznacza, że ta zmiana nie nastąpiła.");
                continue;
            }
            if (!change.noun.equals(noun)) {
                steps.add("Pomijam " + format(change.value) + " " + change.noun + " — pytanie dotyczy " + noun + ".");
                continue;
            }
            boolean add = change.verb.matches("dodano|dołożono|dokupiono|dokupił[oa]?|dostał[oa]?|otrzymał[oa]?|przybyło|zwrócono");
            BigDecimal next = add ? value.add(change.value) : value.subtract(change.value);
            if (!count(next)) return rejected("Z treści wynikałaby ujemna liczba przedmiotów. Sprawdź dane.");
            steps.add(format(value) + (add ? " + " : " − ") + format(change.value) + " = " + format(next) + ".");
            if (add) added = added.add(change.value); else removed = removed.add(change.value);
            value = next;
            if (text.question.contains(change.verb)) eventTotal = eventTotal.add(change.value);
        }
        if (value.add(removed).compareTo(initialValue.add(added)) != 0) return rejected("Nie zgadza się bilans przedmiotów.");
        steps.add("Sprawdzenie: " + format(value) + " + " + format(removed) + " = " + format(initialValue) + " + " + format(added) + ".");
        if (simple) return solution(raw, "DZIAŁANIA", "Zadanie tekstowe", steps, format(value),
                "Kasia miała 18 naklejek i dostała 7. Ile ma teraz?");
        String answer = asksEvent ? "Łącznie " + (text.question.contains("wypożyczono") ? "wypożyczono " : "zwrócono ") + format(eventTotal) + " " + noun + "."
                : "Jest " + format(value) + " " + noun + ".";
        return solution(raw, "ZADANIA TEKSTOWE", "Kilka zmian liczby", steps, answer,
                "W bibliotece było 150 książek. Wypożyczono 38, a potem zwrócono 12. Ile książek jest teraz?");
    }

    private MathHelpSolution twoGroups(String raw, Text text) {
        Matcher total = TOTAL.matcher(text.facts), relation = DIFFERENCE.matcher(text.facts);
        if (!total.find() || !relation.find()) return null;
        if (unaccountedNumbers(text.facts, List.of(range(total), range(relation))) || text.facts.contains("nie jest")) return rejected("Nie potrafię połączyć wszystkich warunków podziału na grupy.");
        String first = MathNouns.key(relation.group(1)), second = MathNouns.key(relation.group(4)), all = MathNouns.key(total.group(2));
        if (!MathNouns.oppositeStudents(first, second) || !all.equals("uczniów")) return rejected("Nie wynika jednoznacznie, że wskazane dwie grupy stanowią całość.");
        BigDecimal sum = decimal(total.group(1)), difference = decimal(relation.group(2));
        BigDecimal smaller = sum.subtract(difference).divide(BigDecimal.valueOf(2));
        BigDecimal larger = smaller.add(difference);
        if (!count(smaller) || !count(larger) || larger.add(smaller).compareTo(sum) != 0
                || larger.subtract(smaller).compareTo(difference) != 0) return rejected("Suma i różnica nie dają nieujemnych, całkowitych liczebności grup.");
        BigDecimal firstValue = relation.group(3).equals("więcej") ? larger : smaller;
        BigDecimal secondValue = sum.subtract(firstValue);
        if (!simpleGroupQuestion(text.question, all, first, second)) return rejected("Danych wystarcza do podania liczby każdej grupy, ale nie do odpowiedzi na dodatkowy warunek pytania.");
        List<String> names = requestedGroups(text.question);
        String answer;
        if (names.size() > 1) answer = format(firstValue) + " " + first + " i " + format(secondValue) + " " + second + ".";
        else {
            String target = names.isEmpty() ? requestedNoun(text.question) : names.getFirst();
            BigDecimal result = target.equals(all) ? sum : target.equals(first) ? firstValue : target.equals(second) ? secondValue : null;
            if (result == null) return rejected("Wskaż, o którą grupę pytasz.");
            answer = format(result) + " " + target + ".";
        }
        return solution(raw, "ZADANIA TEKSTOWE I RÓWNANIA", "Dwie grupy — suma i różnica", List.of(
                "Mniejszą grupę oznaczam przez x. Większa ma x + " + format(difference) + " osób.",
                "x + (x + " + format(difference) + ") = " + format(sum) + ".",
                "x = (" + format(sum) + " − " + format(difference) + ") ÷ 2 = " + format(smaller) + ".",
                "Większa grupa: " + format(smaller) + " + " + format(difference) + " = " + format(larger) + ".",
                "Sprawdzenie sumy: " + format(firstValue) + " + " + format(secondValue) + " = " + format(sum) + ".",
                "Sprawdzenie różnicy: " + format(larger) + " − " + format(smaller) + " = " + format(difference) + "."),
                answer, "W klasie jest 30 uczniów. Dziewcząt jest o 4 więcej niż chłopców. Ile jest dziewcząt i chłopców?");
    }

    private MathHelpSolution fractionOfGroup(String raw, Text text) {
        Matcher total = TOTAL.matcher(text.facts), fraction = FRACTION.matcher(text.facts);
        if (!total.find() || !fraction.find()) return null;
        if (unaccountedNumbers(text.facts, List.of(range(total), range(fraction))) || text.facts.matches(".*\\bnie\\b.*")) return rejected("Zadanie zawiera dodatkowe warunki dotyczące podziału grupy.");
        String all = MathNouns.key(total.group(2)), partName = MathNouns.key(fraction.group(3)), target = requestedNoun(text.question);
        String other = partName.equals("dziewcząt") ? "chłopców" : partName.equals("chłopców") ? "dziewcząt" : "";
        if (!simpleGroupQuestion(text.question, all, partName, other) || target.isEmpty()) return rejected("Brakuje danych o grupie wskazanej w pytaniu.");
        boolean isAll = target.equals(all), isPart = target.equals(partName);
        boolean isRest = all.equals("uczniów") && MathNouns.oppositeStudents(partName, target);
        if (!isAll && !isPart && !isRest) return rejected("Nie wiadomo, ilu jest " + target + ". Podany ułamek dotyczy innej grupy.");
        BigDecimal sum = decimal(total.group(1)), n = decimal(fraction.group(1)), d = decimal(fraction.group(2));
        if (!count(sum) || !count(n) || !count(d) || d.signum() == 0 || n.compareTo(d) > 0) return rejected("Sprawdź liczebność grupy i ułamek.");
        BigDecimal[] division = sum.multiply(n).divideAndRemainder(d);
        if (division[1].signum() != 0) return rejected("Podany ułamek nie daje całkowitej liczby osób.");
        BigDecimal part = division[0], rest = sum.subtract(part);
        if (part.add(rest).compareTo(sum) != 0 || part.multiply(d).compareTo(sum.multiply(n)) != 0) return rejected("Nie zgadza się podział całości.");
        return solution(raw, "UŁAMKI W ZADANIACH", "Ułamek części grupy", List.of(
                "Całość to " + format(sum) + " " + all + ".",
                "Obliczam wskazaną część: " + format(sum) + " · " + format(n) + "/" + format(d) + " = " + format(part) + ".",
                "Pozostała część: " + format(sum) + " − " + format(part) + " = " + format(rest) + ".",
                "Sprawdzenie: " + format(part) + " + " + format(rest) + " = " + format(sum) + "."),
                "Jest " + format(isAll ? sum : isPart ? part : rest) + " " + target + ".",
                "W klasie jest 32 uczniów, a 3/8 to dziewczynki. Ilu jest chłopców?");
    }

    private MathHelpSolution categories(String raw, Text text) {
        String noun = requestedNoun(text.question);
        if (!countable(noun) || !text.question.matches(".*(?:razem|łącznie|wszystkich|w sumie).*")) return null;
        if (!text.facts.matches(".*(?:czerwon|niebiesk|zielon|żółt|biał|czarn|pomarańczow|fioletow).*")) return null;
        List<BigDecimal> values = new ArrayList<>();
        List<String> entries = new ArrayList<>();
        for (String sentence : text.facts.split("(?<!\\d)[.!?]|[.!?](?!\\d)")) {
            if (!Pattern.compile("\\b" + WORD + "\\b").matcher(sentence).find()) continue;
            Matcher matcher = Pattern.compile("(" + N + ")\\s+(" + WORD + ")(?:\\s+(" + WORD + "))?").matcher(sentence);
            while (matcher.find()) {
                String first = matcher.group(2), second = matcher.group(3);
                if (COLOR.matcher(first).matches()) {
                    // A shared noun is allowed only when it actually occurs in this sentence.
                    boolean shared = Pattern.compile("\\p{L}+").matcher(sentence).results().anyMatch(m -> MathNouns.same(m.group(), noun));
                    if (!shared || second != null && !second.matches("i|oraz|a") && !MathNouns.same(second, noun)) return rejected("Nie wiadomo, czy wszystkie kategorie dotyczą " + noun + ".");
                    BigDecimal value = decimal(matcher.group(1));
                    if (!count(value)) return rejected("Liczba przedmiotów musi być całkowita.");
                    values.add(value); entries.add(format(value) + " " + first);
                } else if (MathNouns.same(first, noun)) {
                    return rejected("Zadanie podaje też liczbę całkowitą tej samej grupy. Trzeba wyjaśnić, które dane są jej częściami.");
                } else if (!first.matches("gram\\p{L}*|g|kg|cm|m|zł|lat")) {
                    return rejected("Nie potrafię bezpiecznie przypisać wszystkich liczb do kategorii.");
                }
            }
        }
        if (values.size() < 2) return null;
        if (text.facts.matches(".*\\b(?:nie|zabrano|dodano|sprzedano|zniszczono)\\b.*")) return rejected("Kategorie zawierają dodatkowe zmiany lub przeczenie.");
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return solution(raw, "ZADANIA TEKSTOWE", "Suma różnych kategorii", List.of(
                "Zliczam tylko " + noun + ": " + String.join(", ", entries) + ".",
                String.join(" + ", values.stream().map(RichNarrativeProblemSolver::format).toList()) + " = " + format(sum) + ".",
                "Informacje o masie, długości lub cenie nie są liczbą przedmiotów."),
                "Razem jest " + format(sum) + " " + noun + ".",
                "W pudełku jest 5 czerwonych, 3 niebieskie i 2 zielone klocki. Ile klocków jest razem?");
    }

    private MathHelpSolution purchases(String raw, Text text) {
        if (!text.facts.matches(".*(?:kupił|kupiła|kupiono|zakupiono|zamówiono).*")) return null;
        Matcher matcher = PURCHASE.matcher(text.facts);
        List<Purchase> items = new ArrayList<>();
        List<Range> covered = new ArrayList<>();
        while (matcher.find()) {
            items.add(new Purchase(decimal(matcher.group(1)), matcher.group(2), matcher.group(3).equals("po"), decimal(matcher.group(4))));
            covered.add(range(matcher));
        }
        if (items.size() < 2) return null;
        Matcher paidMatcher = PAID.matcher(text.facts);
        BigDecimal paid = null;
        if (paidMatcher.find()) { paid = decimal(paidMatcher.group(1)); covered.add(range(paidMatcher)); }
        if (unaccountedNumbers(text.facts, covered) || text.facts.matches(".*\\b(?:nie|rabat|zniżka|oddano|zwrócono)\\b.*")) return rejected("Zakup zawiera dodatkowe warunki, których nie mogę pominąć.");
        boolean change = text.question.contains("reszt");
        if (!change && !text.question.matches(".*(?:zapłac|koszt|wyda).*")) return rejected("Doprecyzuj, czy pytasz o koszt zakupów, czy o resztę.");
        if (change && paid == null) return rejected("Aby obliczyć resztę, podaj kwotę przekazaną sprzedawcy.");
        BigDecimal sum = BigDecimal.ZERO;
        List<String> steps = new ArrayList<>();
        for (Purchase item : items) {
            if (!count(item.count) || item.price.signum() < 0) return rejected("Sprawdź liczbę sztuk i cenę.");
            BigDecimal cost = item.perItem ? item.count.multiply(item.price) : item.price;
            steps.add(item.perItem ? format(item.count) + " · " + format(item.price) + " zł = " + format(cost) + " zł."
                    : format(item.count) + " " + item.noun + " kosztuje łącznie " + format(cost) + " zł (cena całej grupy).");
            sum = sum.add(cost);
        }
        steps.add("Koszt wszystkich zakupów: " + format(sum) + " zł.");
        String answer = "Łącznie trzeba zapłacić " + format(sum) + " zł.";
        if (change) {
            if (paid.compareTo(sum) < 0) return rejected("Przekazana kwota nie pokrywa kosztu zakupów — nie można wydać reszty.");
            BigDecimal rest = paid.subtract(sum);
            steps.add(format(paid) + " − " + format(sum) + " = " + format(rest) + " zł.");
            steps.add("Sprawdzenie: " + format(rest) + " + " + format(sum) + " = " + format(paid) + " zł.");
            answer = "Reszta wynosi " + format(rest) + " zł.";
        }
        return solution(raw, "PIENIĄDZE", "Koszt kilku rodzajów produktów", steps, answer,
                "Kupiono 3 zeszyty po 4 zł i 2 długopisy po 5 zł. Ile zapłacono razem?");
    }

    private MathHelpSolution distanceAndTime(String raw, Text text) {
        if (!text.question.matches(".*prędkoś.*")) return null;
        Matcher travel = TRAVEL.matcher(text.facts);
        if (!travel.find()) return null;
        if (text.facts.matches("(?U).*\\bnie\\b.*")) return rejected("Opis podróży zawiera przeczenie — potrzebne są faktycznie przebyta droga i czas.");
        if (unaccountedNumbers(text.facts, List.of(range(travel)))) return rejected("Nie udało się połączyć wszystkich odcinków drogi i czasu.");
        BigDecimal distance = decimal(travel.group(1)), hours = decimal(travel.group(2));
        BigDecimal minutes = travel.group(3) == null ? BigDecimal.ZERO : decimal(travel.group(3));
        BigDecimal totalMinutes = hours.multiply(BigDecimal.valueOf(60)).add(minutes);
        if (totalMinutes.signum() <= 0) return rejected("Czas musi być dodatni.");
        BigDecimal speed = distance.multiply(BigDecimal.valueOf(60)).divide(totalMinutes, 10, RoundingMode.HALF_UP);
        return solution(raw, "PRĘDKOŚĆ, DROGA, CZAS", "Prędkość z drogi i czasu", List.of(
                "Cały czas: " + format(hours) + " · 60 + " + format(minutes) + " = " + format(totalMinutes) + " minut.",
                "Prędkość: " + format(distance) + " · 60 ÷ " + format(totalMinutes) + " = " + format(speed) + " km/h.",
                "Uwzględniam zarówno godziny, jak i minuty."),
                "Średnia prędkość wynosi " + format(speed) + " km/h.",
                "Rowerzysta przejechał 36 km w 2 godziny. Z jaką prędkością jechał?");
    }

    private static boolean simpleInventoryQuestion(String question, String noun) {
        String remaining = question.replace(noun, "");
        for (String word : question.split("[^\\p{L}]+")) if (MathNouns.same(word, noun)) remaining = remaining.replace(word, "");
        return remaining.replaceAll("\\b(?:ile|ilu|ma|mu|jej|jest|są|teraz|obecnie|zostało|pozostało|książek)\\b", "").replaceAll("[\\s?.]", "").isEmpty();
    }
    private static boolean simpleGroupQuestion(String question, String... nouns) {
        String rest = question;
        for (String word : question.split("[^\\p{L}]+")) {
            for (String noun : nouns) if (MathNouns.same(word, noun)) rest = rest.replaceAll("\\b" + Pattern.quote(word) + "\\b", "");
        }
        return rest.replaceAll("\\b(?:ile|ilu|jest|są|było|ma|teraz|w|klasie|grupie|i|a|oraz|wszystkich|razem|łącznie)\\b", "")
                .replaceAll("[\\s?.]", "").isEmpty();
    }
    private static List<String> requestedGroups(String question) {
        return Pattern.compile("\\p{L}+").matcher(question).results().map(m -> MathNouns.key(m.group()))
                .filter(n -> n.equals("dziewcząt") || n.equals("chłopców")).distinct().toList();
    }
    private static String requestedNoun(String question) {
        Matcher matcher = Pattern.compile("^(?:ile|ilu)\\s+(?:(?:jest|są|było|wszystkich)\\s+)*(" + WORD + ")").matcher(question);
        if (!matcher.find()) return "";
        String word = matcher.group(1);
        return word.matches("ma|mu|jej|teraz|pozostało|zostało|jest|otrzymano|zapłacono") ? "" : MathNouns.key(word);
    }
    private static boolean countable(String noun) {
        return List.of("książek", "długopisów", "naklejek", "klocków", "kasztanów", "cukierków", "jabłek", "zeszytów", "kredek", "piłek").contains(MathNouns.key(noun));
    }
    private static boolean unaccountedNumbers(String text, List<Range> ranges) {
        return NUMBER.matcher(text).results().anyMatch(m -> ranges.stream().noneMatch(r -> m.start() >= r.start && m.end() <= r.end));
    }
    private static Text split(String raw) {
        String text = raw.toLowerCase(Locale.ROOT).replace('−', '-').replaceAll("\\s+", " ").trim();
        Matcher options = OPTIONS.matcher(text);
        if (options.find()) text = text.substring(0, options.start()).trim();
        Matcher question = ASK.matcher(text);
        if (!question.find()) return new Text(text, "");
        return new Text(text.substring(0, question.start()).trim(), text.substring(question.start()).trim());
    }
    private static Range range(Matcher m) { return new Range(m.start(), m.end()); }
    private static boolean count(BigDecimal n) { return n.signum() >= 0 && n.stripTrailingZeros().scale() <= 0; }
    private static BigDecimal decimal(String n) { return new BigDecimal(n.replace(',', '.')); }
    private static String format(BigDecimal n) { return n.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static MathHelpSolution rejected(String reason) {
        return new MathHelpSolution("OUT_OF_SCOPE", "Potrzebuję doprecyzowania",
                List.of(reason, "Sprawdź, czy pytanie i dane odnoszą się do tej samej wielkości."),
                "Na podstawie tej treści nie mogę podać pewnej odpowiedzi.", "Wpisz pełne dane i pytanie.", false);
    }
    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) {
        return new MathHelpSolution(topic, title, List.copyOf(steps), SolutionOptionMatcher.attach(raw, answer), similar, true);
    }
    private record Text(String facts, String question) {}
    private record Range(int start, int end) {}
    private record Event(String verb, BigDecimal value, String noun, boolean negated) {}
    private record Purchase(BigDecimal count, String noun, boolean perItem, BigDecimal price) {}
}
