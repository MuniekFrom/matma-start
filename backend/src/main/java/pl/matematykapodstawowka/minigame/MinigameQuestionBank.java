package pl.matematykapodstawowka.minigame;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public final class MinigameQuestionBank {
    public record Round(String id, String kind, String question, List<String> options, String answer,
                        String explanation, List<String> steps, String hint, String visual) {}

    private static final Map<String, List<Round>> BANK = create();

    private MinigameQuestionBank() {}

    public static List<Round> all(String gameId) {
        List<Round> rounds = BANK.get(gameId);
        if (rounds == null) throw new IllegalArgumentException("Nieznana minigra.");
        return rounds;
    }

    public static Round find(String gameId, String id) {
        return all(gameId).stream().filter(round -> round.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Nieznane pytanie minigry."));
    }

    public static int roundCount(String gameId) {
        return switch (gameId) {
            case "RESULT_HUNTER", "ROMAN_CIPHER" -> 5;
            case "PROBABILITY_LAB" -> 1;
            case "NUMBER_RUNNER", "ERROR_DETECTIVE", "PROPORTION_DUEL" -> 4;
            case "FRACTION_FACTORY", "GEOMETRY_MASTER", "ESCAPE_ROOM" -> 3;
            case "MATH_SHOP" -> 2;
            default -> throw new IllegalArgumentException("Nieznana minigra.");
        };
    }

    public static List<Round> draw(String gameId, Set<String> exclude) {
        List<Round> all = all(gameId);
        List<Round> result = new ArrayList<>();
        switch (gameId) {
            case "MATH_SHOP" -> {
                take(all, "EXACT", 1, exclude, result);
                take(all, "CHANGE", 1, exclude, result);
            }
            case "FRACTION_FACTORY" -> {
                take(all, "PAINT", 2, exclude, result);
                take(all, "COMPARE", 1, exclude, result);
            }
            case "ROMAN_CIPHER" -> {
                take(all, "READ", 2, exclude, result);
                take(all, "WRITE", 2, exclude, result);
                takeAny(all, 1, exclude, result);
                Collections.shuffle(result);
            }
            case "GEOMETRY_MASTER", "ESCAPE_ROOM" -> {
                List<String> kinds = all.stream().map(Round::kind).distinct().collect(Collectors.toCollection(ArrayList::new));
                Collections.shuffle(kinds);
                for (int i = 0; i < 3; i++) take(all, kinds.get(i), 1, exclude, result);
                Collections.shuffle(result);
            }
            default -> {
                for (String kind : all.stream().map(Round::kind).distinct().toList()) {
                    take(all, kind, 1, exclude, result);
                }
                takeAny(all, roundCount(gameId) - result.size(), exclude, result);
                Collections.shuffle(result);
            }
        }
        return result.stream().map(MinigameQuestionBank::shuffleOptions).toList();
    }

    private static void take(List<Round> all, String kind, int count, Set<String> exclude, List<Round> output) {
        List<Round> choices = all.stream().filter(round -> round.kind().equals(kind) && !exclude.contains(round.id())
                && output.stream().noneMatch(selected -> selected.id().equals(round.id()))).collect(Collectors.toCollection(ArrayList::new));
        if (choices.size() < count) {
            choices = all.stream().filter(round -> round.kind().equals(kind)
                    && output.stream().noneMatch(selected -> selected.id().equals(round.id()))).collect(Collectors.toCollection(ArrayList::new));
        }
        Collections.shuffle(choices);
        output.addAll(choices.subList(0, count));
    }

    private static void takeAny(List<Round> all, int count, Set<String> exclude, List<Round> output) {
        if (count <= 0) return;
        List<Round> choices = all.stream().filter(round -> !exclude.contains(round.id())
                && output.stream().noneMatch(selected -> selected.id().equals(round.id()))).collect(Collectors.toCollection(ArrayList::new));
        if (choices.size() < count) {
            choices = all.stream().filter(round -> output.stream().noneMatch(selected -> selected.id().equals(round.id())))
                    .collect(Collectors.toCollection(ArrayList::new));
        }
        Collections.shuffle(choices);
        output.addAll(choices.subList(0, count));
    }

    private static Round shuffleOptions(Round round) {
        List<String> options = new ArrayList<>(round.options());
        Collections.shuffle(options);
        return new Round(round.id(), round.kind(), round.question(), options, round.answer(),
                round.explanation(), round.steps(), round.hint(), round.visual());
    }

    private static Map<String, List<Round>> create() {
        Map<String, List<Round>> bank = new LinkedHashMap<>();
        bank.put("RESULT_HUNTER", arithmetic("H", false));
        bank.put("NUMBER_RUNNER", arithmetic("N", true));
        bank.put("MATH_SHOP", shop());
        bank.put("FRACTION_FACTORY", fractions());
        bank.put("ERROR_DETECTIVE", detective());
        bank.put("GEOMETRY_MASTER", geometry());
        bank.put("PROPORTION_DUEL", proportions());
        bank.put("ROMAN_CIPHER", roman());
        bank.put("PROBABILITY_LAB", probability());
        bank.put("ESCAPE_ROOM", escape());
        bank.replaceAll((key, value) -> List.copyOf(value));
        return Map.copyOf(bank);
    }

    private static List<Round> arithmetic(String prefix, boolean axis) {
        List<Round> rounds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            int a = (axis ? 11 : 24) + i * 3, b = 7 + i;
            rounds.add(number(prefix + "A" + i, "ADD", a + " + " + b + " = ?", a + b, 2,
                    "Dodaj " + b + " do " + a + "."));
            int c = 48 + i * 5, d = 9 + i;
            rounds.add(number(prefix + "S" + i, "SUB", c + " − " + d + " = ?", c - d, 2,
                    "Odejmij " + d + " od " + c + "."));
            int e = 3 + i, f = 4 + (i % 5);
            rounds.add(number(prefix + "M" + i, "MUL", e + " · " + f + " = ?", e * f, 3,
                    "Pomnóż " + e + " przez " + f + "."));
            int g = 6 + i, h = 2 + (i % 6);
            rounds.add(number(prefix + "D" + i, "DIV", (g * h) + " : " + h + " = ?", g, 1,
                    "Sprawdź mnożeniem: " + g + " · " + h + " = " + (g * h) + "."));
        }
        return rounds;
    }

    private static List<Round> shop() {
        String[] items = {"jabłka", "zeszyt", "sok", "bilet", "kredki", "kanapkę", "notes", "farby", "owoce", "książkę"};
        List<Round> rounds = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            int price = 11 + i;
            rounds.add(new Round("S-E" + i, "EXACT", "Kupujesz " + items[i % items.length] + " za " + price
                    + " zł. Ułóż dokładną kwotę.", List.of(), String.valueOf(price),
                    "Dokładna zapłata to " + price + " zł.", List.of(), "", ""));
            int paid = i % 2 == 0 ? 50 : 100;
            int cost = 17 + i;
            int change = paid - cost;
            rounds.add(new Round("S-C" + i, "CHANGE", "Płacisz " + paid + " zł za zakup wart "
                    + cost + " zł. Ułóż należną resztę.", List.of(), String.valueOf(change),
                    paid + " − " + cost + " = " + change + " zł.", List.of(), "", ""));
        }
        return rounds;
    }

    private static List<Round> fractions() {
        List<Round> rounds = new ArrayList<>();
        int index = 0;
        for (int denominator = 3; denominator <= 8 && index < 20; denominator++) {
            for (int numerator = 1; numerator < denominator && index < 20; numerator++) {
                String part = numerator + "/" + denominator;
                String shape = index % 2 == 0 ? "pizzy" : "tabliczki czekolady";
                rounds.add(new Round("F-P" + index, "PAINT", "Zamaluj " + part + " " + shape + ".",
                        List.of(), part, "Zamaluj " + numerator + " z " + denominator + " równych części.",
                        List.of(), "", shape));
                index++;
            }
        }
        for (int i = 0; i < 20; i++) {
            int denominator = 3 + i;
            String left, right, answer;
            if (i % 3 == 0) {
                left = "1/" + denominator;
                right = "2/" + (denominator * 2);
                answer = "=";
            } else if (i % 3 == 1) {
                left = "1/" + denominator;
                right = "2/" + denominator;
                answer = "<";
            } else {
                left = "2/" + denominator;
                right = "1/" + denominator;
                answer = ">";
            }
            rounds.add(new Round("F-C" + i, "COMPARE", "Porównaj " + left + " i " + right + ". Jaki znak wstawisz?",
                    List.of("<", "=", ">"), answer, "Porównaj części tej samej całości.", List.of(), "", ""));
        }
        return rounds;
    }

    private static List<Round> detective() {
        List<Round> rounds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            int a = 35 + i * 4, b = 8 + i, good = a + b, wrong = good + 10;
            rounds.add(new Round("E-A" + i, "ADD", "W którym kroku dodawania " + a + " + " + b + " jest pierwszy błąd?",
                    List.of("Krok 1", "Krok 2", "Krok 3"), "Krok 2", a + " + " + b + " = " + good + ".",
                    List.of("Dodajemy " + a + " i " + b + ".", a + " + " + b + " = " + wrong + ".",
                            "Zatem wynik wynosi " + wrong + "."), "", ""));
            int denominator = 5 + i, first = 1 + i % 2, second = 1;
            rounds.add(new Round("E-F" + i, "FRACTION", "W którym kroku dodawania " + first + "/" + denominator + " i 1/" + denominator + " jest pierwszy błąd?",
                    List.of("Krok 1", "Krok 2", "Krok 3"), "Krok 3",
                    first + "/" + denominator + " + 1/" + denominator + " = " + (first + second) + "/" + denominator + ".",
                    List.of("Mianowniki obu ułamków to " + denominator + ".", "Dodajemy liczniki: " + first + " + 1 = " + (first + second) + ".",
                            "Wynik to " + (first + second) + "/" + (denominator * 2) + "."), "", ""));
            int side = 5 + i, perimeter = side * 4;
            rounds.add(new Round("E-G" + i, "GEOMETRY", "Kwadrat ma bok " + side + " cm. W którym kroku jest pierwszy błąd?",
                    List.of("Krok 1", "Krok 2", "Krok 3"), "Krok 2",
                    "Obwód to 4 · " + side + " = " + perimeter + " cm.",
                    List.of("Kwadrat ma cztery równe boki.", "Obwód = " + side + " · " + side + ".",
                            "Obwód wynosi " + (side * side) + " cm²."), "", ""));
            int x = 2 + i, add = 3 + i, sum = x + add;
            rounds.add(new Round("E-X" + i, "EQUATION", "Rozwiąż równanie x + " + add + " = " + sum + ". Który krok jest pierwszy błędny?",
                    List.of("Krok 1", "Krok 2", "Krok 3"), "Krok 3",
                    "x = " + sum + " − " + add + " = " + x + ".",
                    List.of("x + " + add + " = " + sum + ".", "x = " + sum + " − " + add + ".",
                            "x = " + sum + " + " + add + "."), "", ""));
        }
        return rounds;
    }

    private static List<Round> geometry() {
        List<Round> rounds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            int a = 5 + i, b = 3 + i % 4, area = a * b, perimeter = 2 * (a + b);
            rounds.add(measure("G-A" + i, "RECT_AREA", "Prostokąt ma boki " + a + " cm i " + b
                    + " cm. Jakie ma pole?", area, "cm²", a + " · " + b + " = " + area + " cm².",
                    "Prostokąt: " + a + " cm × " + b + " cm"));
            rounds.add(measure("G-P" + i, "RECT_PERIMETER", "Prostokąt ma boki " + a + " cm i " + b
                    + " cm. Jaki ma obwód?", perimeter, "cm", "2 · (" + a + " + " + b + ") = " + perimeter + " cm.",
                    "Prostokąt: " + a + " cm × " + b + " cm"));
            int side = 3 + i, square = side * side;
            rounds.add(measure("G-S" + i, "SQUARE_AREA", "Kwadrat ma bok " + side + " cm. Jakie ma pole?",
                    square, "cm²", side + " · " + side + " = " + square + " cm².", "Kwadrat: bok " + side + " cm"));
            int base = 4 + i * 2, height = 3 + i % 5, triangle = base * height / 2;
            rounds.add(measure("G-T" + i, "TRIANGLE_AREA", "Trójkąt ma podstawę " + base + " cm i wysokość "
                    + height + " cm. Jakie ma pole?", triangle, "cm²",
                    base + " · " + height + " : 2 = " + triangle + " cm².",
                    "Trójkąt: podstawa " + base + " cm, wysokość " + height + " cm"));
        }
        return rounds;
    }

    private static List<Round> proportions() {
        List<Round> rounds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            int perPerson = 50 + i * 10, people = 4 + i % 3, target = people + 2;
            rounds.add(number("P-R" + i, "RECIPE", "Dla " + people + " osób potrzeba " + (perPerson * people)
                    + " g mąki. Ile potrzeba na " + target + " osób?", perPerson * target, 20,
                    "Na osobę przypada " + perPerson + " g; pomnóż przez " + target + ".", " g"));
            int mapCm = 2 + i % 3, perCm = 3 + i, wantedCm = mapCm + 2;
            rounds.add(number("P-M" + i, "MAP", mapCm + " cm na mapie odpowiada " + (mapCm * perCm)
                    + " km. Ile kilometrów oznacza " + wantedCm + " cm?", wantedCm * perCm, 2,
                    "Każdy centymetr to " + perCm + " km.", " km"));
            int unitPrice = 3 + i, quantity = 2 + i % 4, wanted = quantity + 2;
            rounds.add(number("P-C" + i, "PRICE", quantity + " kg jabłek kosztuje " + (quantity * unitPrice)
                    + " zł. Ile kosztuje " + wanted + " kg?", wanted * unitPrice, 2,
                    "Kilogram kosztuje " + unitPrice + " zł.", " zł"));
            int speed = 20 + i * 5, hours = 2 + i % 3, wantedHours = hours + 1;
            rounds.add(number("P-S" + i, "SPEED", "W " + hours + " godziny rowerzysta pokonuje "
                    + (speed * hours) + " km. Ile pokona w " + wantedHours + " godzin przy tej samej prędkości?",
                    speed * wantedHours, 10, "W godzinę pokonuje " + speed + " km.", " km"));
        }
        return rounds;
    }

    private static List<Round> roman() {
        List<Round> rounds = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            int number = 14 + i * 4;
            rounds.add(new Round("R-R" + i, "READ", "Co oznacza " + toRoman(number) + "?",
                    List.of(String.valueOf(number - 1), String.valueOf(number), String.valueOf(number + 1)),
                    String.valueOf(number), toRoman(number) + " = " + number + ".", List.of(), "", ""));
            int write = 17 + i * 4;
            rounds.add(new Round("R-W" + i, "WRITE", "Jak zapisać " + write + " cyframi rzymskimi?",
                    List.of(toRoman(write - 1), toRoman(write), toRoman(write + 1)),
                    toRoman(write), write + " = " + toRoman(write) + ".", List.of(), "", ""));
        }
        return rounds;
    }

    private static String toRoman(int number) {
        int[] values = {100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] symbols = {"C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            while (number >= values[i]) {
                result.append(symbols[i]);
                number -= values[i];
            }
        }
        return result.toString();
    }

    private static List<Round> probability() {
        List<Round> rounds = new ArrayList<>();
        String[] chances = {"", "1/6", "1/3", "1/2", "2/3", "5/6"};
        String[] contexts = {"Rzucasz uczciwą kostką.", "W grze losujesz wynik rzutu kostką.",
                "W laboratorium sprawdzasz rzut uczciwą kostką.", "Przed rzutem kostką wybierasz wygrywające oczka."};
        for (int mask = 1; mask <= 40; mask++) {
            List<String> winning = new ArrayList<>();
            for (int side = 1; side <= 6; side++) {
                if ((mask & (1 << (side - 1))) != 0) winning.add(String.valueOf(side));
            }
            int count = winning.size();
            String joined = String.join(", ", winning);
            rounds.add(new Round("L-" + mask, "DIE_EVENT", contexts[(mask - 1) % contexts.length]
                    + " Wygrywają oczka: " + joined + ". Jakie jest prawdopodobieństwo wygranej?",
                    List.of("1/6", "1/3", "1/2", "2/3", "5/6"), chances[count],
                    "Wygrywa " + count + " z 6 równych wyników, więc szansa to " + chances[count] + ".",
                    List.of(), "Policz wygrywające ścianki spośród sześciu.", String.join(",", winning)));
        }
        return rounds;
    }
    private static List<Round> escape() {
        String[] nouns = {"kluczy", "książek", "monet", "gwiazd", "kart", "kamieni", "biletów", "lamp", "pudełek", "klocków"};
        List<Round> rounds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String noun = nouns[i], id = "X-" + i;
            int a = 8 + i, b = 4 + i, sum = a + b;
            rounds.add(number(id + "A", "ADD", "W skrzyni jest " + a + " " + noun + ", a obok " + b
                    + ". Ile jest razem?", sum, 2, a + " + " + b + " = " + sum + "."));
            int start = 30 + i * 3, left = 6 + i, remaining = start - left;
            rounds.add(number(id + "S", "SUB", "Było " + start + " " + noun + ". Zabrano " + left
                    + ". Ile zostało?", remaining, 2, start + " − " + left + " = " + remaining + "."));
            int boxes = 3 + i % 4, each = 4 + i, product = boxes * each;
            rounds.add(number(id + "M", "MUL", "Na " + boxes + " półkach jest po " + each + " szt. " + noun
                    + ". Ile jest razem?", product, 2, boxes + " · " + each + " = " + product + "."));
            int shares = 2 + i % 5, per = 5 + i, total = shares * per;
            rounds.add(number(id + "D", "DIV", total + " " + noun + " podzielono równo między "
                    + shares + " osoby. Ile dostanie każda?", per, 1, total + " : " + shares + " = " + per + "."));
        }
        return rounds;
    }

    private static Round number(String id, String kind, String question, int answer, int gap, String explanation) {
        return number(id, kind, question, answer, gap, explanation, "");
    }

    private static Round number(String id, String kind, String question, int answer, int gap,
                                String explanation, String unit) {
        String correct = answer + unit;
        return new Round(id, kind, question,
                List.of((answer - gap) + unit, correct, (answer + gap) + unit), correct,
                explanation, List.of(), "Wybierz działanie pasujące do treści i sprawdź rachunek.", "");
    }

    private static Round measure(String id, String kind, String question, int answer, String unit,
                                 String explanation, String visual) {
        return new Round(id, kind, question,
                List.of((answer - 2) + " " + unit, answer + " " + unit, (answer + 2) + " " + unit),
                answer + " " + unit, explanation, List.of(), "", visual);
    }
}
