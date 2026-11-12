package pl.matematykapodstawowka.curriculum;

import org.springframework.stereotype.Component;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Component
class PracticeExerciseFactory {

    GeneratedExercise create(TopicEntity topic, LessonEntity lesson, int variant) {
        String topicId = topic.getId().toLowerCase(Locale.ROOT);
        String lessonText = (lesson.getId() + " " + lesson.getTitle()).toLowerCase(Locale.ROOT);
        int seed = Math.floorMod(Objects.hash(lesson.getId(), variant), 1_000_000);
        String difficulty = variant % 8 < 3 ? "EASY" : variant % 8 < 6 ? "MEDIUM" : "HARD";

        if (lessonText.contains("roman") || lessonText.contains("rzymsk")) {
            return roman(seed, variant, difficulty);
        }
        if (topicId.contains("fraction") || topicId.contains("equal-parts") || topicId.contains("numbers-fractions")) {
            return fractions(seed, lessonText, variant, difficulty, topic.getGradeNumber());
        }
        if (topicId.contains("decimal")) {
            return decimals(seed, lessonText, variant, difficulty);
        }
        if (topicId.contains("percent") || lessonText.contains("procent")) {
            return percentages(seed, lessonText, variant, difficulty);
        }
        if (topicId.contains("algebra") || topicId.contains("equation") || lessonText.contains("równan") || lessonText.contains("wyraż")) {
            return algebra(seed, lessonText, variant, difficulty);
        }
        if (topicId.contains("powers-roots") || lessonText.contains("potęg") || lessonText.contains("pierwiast")) {
            return powersAndRoots(seed, lessonText, variant, difficulty);
        }
        if (topicId.contains("speed-distance-time")) {
            return speedDistanceTime(seed, lessonText, variant, difficulty);
        }
        if (topicId.contains("area") || topicId.contains("polygon-areas") || lessonText.contains("pole ")) {
            return areas(seed, lessonText, variant, difficulty);
        }
        if (topicId.contains("solid") || topicId.contains("volume") || topicId.contains("prism") || topicId.contains("pyramid")) {
            return solids(seed, lessonText, variant, difficulty);
        }
        if (topicId.contains("geometry") || topicId.contains("plane-figures") || topicId.contains("circle") || topicId.contains("symmetry")) {
            return geometry(seed, lessonText, variant, difficulty);
        }
        if (topicId.contains("time-money") || topicId.contains("measurement") || topicId.contains("everyday-numbers") || lessonText.contains("jednost")) {
            return measurements(seed, lessonText, variant, difficulty, topic.getGradeNumber());
        }
        if (topicId.contains("statistics") || topicId.contains("probability") || topicId.contains("data-patterns")) {
            return dataAndProbability(seed, lessonText, variant, difficulty, topic.getGradeNumber());
        }
        if (topicId.contains("math-applications")) {
            return applications(seed, lessonText, variant, difficulty);
        }
        if (topicId.contains("word-problems")) {
            return wordProblem(seed, variant, difficulty, topic.getGradeNumber());
        }
        if (topicId.contains("multiplication-division")) {
            return multiplicationDivision(seed, variant, difficulty, topic.getGradeNumber());
        }
        if (topicId.contains("addition-subtraction") || topicId.contains("written-calculations")) {
            return additionSubtraction(seed, variant, difficulty, topic.getGradeNumber());
        }
        if (topicId.contains("integer") || topicId.contains("signed-numbers") || lessonText.contains("ujem")) {
            return integers(seed, variant, difficulty);
        }
        if (topicId.contains("natural-properties") || lessonText.contains("dzielnik") || lessonText.contains("wielokrot") || lessonText.contains("podzielno")) {
            return naturalProperties(seed, lessonText, variant, difficulty);
        }
        if (topicId.contains("number") || topicId.contains("operations")) {
            return numberBasics(seed, lessonText, variant, difficulty, topic.getGradeNumber());
        }
        return additionSubtraction(seed, variant, difficulty, topic.getGradeNumber());
    }

    private GeneratedExercise numberBasics(int seed, String lesson, int variant, String difficulty, int grade) {
        int limit = grade == 1 ? 20 : grade == 2 ? 100 : grade == 3 ? 1000 : 100_000;
        int a = value(seed, 1, limit - 2);
        int b = value(seed / 7 + variant * 31, 1, limit - 2);
        if (lesson.contains("porówn") || lesson.contains("compare")) {
            if (a == b) b = Math.min(limit, b + 1);
            String sign = a > b ? ">" : "<";
            return exercise("Wstaw właściwy znak: > albo <.", a + " ? " + b, difficulty,
                    "Porównaj najpierw cyfry o największej wartości.", answers(sign),
                    a + (a > b ? " jest większe od " : " jest mniejsze od ") + b + ", więc wpisujemy znak " + sign + ".");
        }
        if (lesson.contains("zaokr") || lesson.contains("round")) {
            int number = value(seed, 11, Math.max(99, limit - 1));
            int rounded = ((number + 5) / 10) * 10;
            return exercise("Zaokrąglij liczbę do pełnych dziesiątek.", "Zaokrąglij " + number + " do dziesiątek.", difficulty,
                    "Sprawdź cyfrę jedności: 0–4 zaokrąglamy w dół, 5–9 w górę.", answers(String.valueOf(rounded)),
                    "Cyfra jedności to " + number % 10 + ", dlatego otrzymujemy " + rounded + ".");
        }
        if (lesson.contains("oś") || lesson.contains("order") || lesson.contains("wstecz")) {
            int step = grade <= 2 ? value(seed, 1, 5) : value(seed, 2, 20);
            int start = Math.min(limit - 2 * step, value(seed / 3, 0, limit / 2));
            return exercise("Uzupełnij ciąg liczbowy.", start + ", " + (start + step) + ", " + (start + 2 * step) + ", ?", difficulty,
                    "Sprawdź, o ile zwiększa się każda kolejna liczba.", answers(String.valueOf(start + 3 * step)),
                    "Za każdym razem dodajemy " + step + ", więc kolejna liczba to " + (start + 3 * step) + ".");
        }
        int place = grade <= 2 ? 10 : grade == 3 ? 100 : 1000;
        int number = value(seed, place, Math.max(place + 1, limit));
        int digit = (number / place) % 10;
        return exercise("Odczytaj wartość cyfry w liczbie.", "Jaką wartość ma cyfra " + digit + " w liczbie " + number + " na miejscu " + placeName(place) + "?", difficulty,
                "Pomnóż cyfrę przez wartość jej pozycji.", answers(String.valueOf(digit * place)),
                digit + " · " + place + " = " + (digit * place) + ".");
    }

    private GeneratedExercise additionSubtraction(int seed, int variant, String difficulty, int grade) {
        int limit = grade == 1 ? 20 : grade == 2 ? 100 : grade == 3 ? 1000 : 100_000;
        int a = value(seed, 3, Math.max(8, limit / 2));
        int b = value(seed / 5 + variant * 19, 2, Math.max(5, limit / 3));
        int larger = Math.max(a, b) + b;
        return switch (variant % 6) {
            case 0 -> exercise("Oblicz sumę.", a + " + " + b + " = ?", difficulty,
                    "Dodaj najpierw pełne dziesiątki, a potem jedności.", answers(String.valueOf(a + b)),
                    a + " + " + b + " = " + (a + b) + ". Wynik można sprawdzić odejmowaniem.");
            case 1 -> exercise("Oblicz różnicę.", larger + " − " + b + " = ?", difficulty,
                    "Odejmuj kolejno większe części liczby.", answers(String.valueOf(larger - b)),
                    larger + " − " + b + " = " + (larger - b) + ". Sprawdzenie: " + (larger - b) + " + " + b + " = " + larger + ".");
            case 2 -> exercise("Znajdź brakujący składnik.", a + " + ? = " + (a + b), difficulty,
                    "Od sumy odejmij znany składnik.", answers(String.valueOf(b)),
                    (a + b) + " − " + a + " = " + b + ", więc brakującą liczbą jest " + b + ".");
            case 3 -> exercise("Rozwiąż zadanie z odejmowaniem.",
                    "W bibliotece było " + larger + " książek. Wypożyczono " + b + ". Ile książek zostało?", difficulty,
                    "Od liczby wszystkich książek odejmij wypożyczone.", answers(String.valueOf(larger - b)),
                    larger + " − " + b + " = " + (larger - b) + ". Zostało " + (larger - b) + " książek.");
            case 4 -> exercise("Oblicz, o ile więcej.",
                    "Kasia zebrała " + (a + b) + " punktów, a Bartek " + a + ". O ile więcej punktów ma Kasia?", difficulty,
                    "Aby znaleźć różnicę, odejmij mniejszy wynik od większego.", answers(String.valueOf(b)),
                    (a + b) + " − " + a + " = " + b + ". Kasia ma o " + b + " punktów więcej.");
            default -> {
                int removed = value(seed / 13 + variant, 1, Math.max(1, Math.min(10, a + b - 1)));
                yield exercise("Wykonaj działania w odpowiedniej kolejności.",
                        "Do pudełka włożono " + a + " czerwonych i " + b + " niebieskich klocków, a potem wyjęto " + removed + ". Ile zostało?", difficulty,
                        "Najpierw dodaj klocki, a potem odejmij wyjęte.", answers(String.valueOf(a + b - removed)),
                        a + " + " + b + " − " + removed + " = " + (a + b - removed) + ".");
            }
        };
    }

    private GeneratedExercise multiplicationDivision(int seed, int variant, String difficulty, int grade) {
        int maxFactor = grade <= 2 ? 10 : grade == 3 ? 12 : 30;
        int a = value(seed, 2, maxFactor);
        int b = value(seed / 11 + variant * 13, 2, maxFactor);
        return switch (variant % 6) {
            case 0 -> exercise("Oblicz iloczyn.", a + " · " + b + " = ?", difficulty,
                    "Możesz potraktować mnożenie jako dodawanie równych grup.", answers(String.valueOf(a * b)),
                    a + " grup po " + b + " daje " + (a * b) + ".");
            case 1 -> exercise("Wykonaj dzielenie.", (a * b) + " : " + a + " = ?", difficulty,
                    "Znajdź liczbę, którą trzeba pomnożyć przez dzielnik.", answers(String.valueOf(b)),
                    "Ponieważ " + a + " · " + b + " = " + (a * b) + ", więc " + (a * b) + " : " + a + " = " + b + ".");
            case 2 -> exercise("Policz elementy w równych rzędach.",
                    "Na tablicy ułożono " + a + " rzędów po " + b + " magnesów. Ile jest wszystkich magnesów?", difficulty,
                    "Liczbę rzędów pomnóż przez liczbę elementów w rzędzie.", answers(String.valueOf(a * b)),
                    a + " · " + b + " = " + (a * b) + ". Na tablicy jest " + (a * b) + " magnesów.");
            case 3 -> exercise("Rozdziel po równo.",
                    (a * b) + " kredek rozdzielono równo między " + a + " osób. Ile kredek dostała każda osoba?", difficulty,
                    "Podziel wszystkie kredki przez liczbę osób.", answers(String.valueOf(b)),
                    (a * b) + " : " + a + " = " + b + ". Każda osoba dostała " + b + " kredek.");
            case 4 -> exercise("Znajdź brakujący czynnik.", a + " · ? = " + (a * b), difficulty,
                    "Podziel iloczyn przez znany czynnik.", answers(String.valueOf(b)),
                    (a * b) + " : " + a + " = " + b + ", więc brakujący czynnik to " + b + ".");
            default -> {
                int used = Math.min(b, Math.max(1, b / 2));
                yield exercise("Rozwiąż zadanie w dwóch krokach.",
                        "Przygotowano " + a + " pudełek po " + b + " ciastek. Z każdego pudełka zjedzono po " + used + ". Ile ciastek zostało?", difficulty,
                        "Oblicz, ile zostało w jednym pudełku, a potem pomnóż przez liczbę pudełek.", answers(String.valueOf(a * (b - used))),
                        b + " − " + used + " = " + (b - used) + ", a następnie " + a + " · " + (b - used) + " = " + (a * (b - used)) + ".");
            }
        };
    }

    private GeneratedExercise wordProblem(int seed, int variant, String difficulty, int grade) {
        int max = grade == 1 ? 12 : grade == 2 ? 40 : grade == 3 ? 120 : 500;
        int a = value(seed, 4, max);
        int b = value(seed / 9 + variant * 23, 2, Math.max(3, max / 2));
        if (variant % 6 == 0) {
            return exercise("Rozwiąż zadanie tekstowe.", "W pudełku było " + a + " klocków. Dołożono " + b + ". Ile klocków jest teraz?", difficulty,
                    "Słowo „dołożono” wskazuje na dodawanie.", answers(String.valueOf(a + b)),
                    "Zapisujemy działanie " + a + " + " + b + " = " + (a + b) + ". Odpowiedź: jest " + (a + b) + " klocków.");
        }
        if (variant % 6 == 1) {
            int total = a + b;
            return exercise("Rozwiąż zadanie tekstowe.", "Na półce było " + total + " książek. Wypożyczono " + b + ". Ile zostało?", difficulty,
                    "Słowo „zostało” zwykle oznacza odejmowanie.", answers(String.valueOf(a)),
                    total + " − " + b + " = " + a + ". Na półce zostało " + a + " książek.");
        }
        if (variant % 6 == 2) {
            return exercise("Rozwiąż zadanie na dwa kroki.", "Ola miała " + a + " naklejek, dostała " + b + ", a potem oddała 2. Ile ma teraz?", difficulty,
                    "Najpierw dodaj otrzymane naklejki, potem odejmij oddane.", answers(String.valueOf(a + b - 2)),
                    a + " + " + b + " − 2 = " + (a + b - 2) + ".");
        }
        if (variant % 6 == 3) {
            return exercise("Odnajdź liczbę początkową.",
                    "Po dołożeniu " + b + " żetonów w woreczku jest " + (a + b) + " żetonów. Ile było na początku?", difficulty,
                    "Od liczby końcowej odejmij dołożone żetony.", answers(String.valueOf(a)),
                    (a + b) + " − " + b + " = " + a + ". Na początku było " + a + " żetonów.");
        }
        if (variant % 6 == 4) {
            int groups = Math.max(2, Math.min(10, b));
            int perGroup = Math.max(2, Math.min(12, a));
            return exercise("Rozwiąż zadanie o równych grupach.",
                    "W " + groups + " koszykach jest po " + perGroup + " jabłek. Ile jabłek jest razem?", difficulty,
                    "Pomnóż liczbę koszyków przez liczbę jabłek w każdym.", answers(String.valueOf(groups * perGroup)),
                    groups + " · " + perGroup + " = " + (groups * perGroup) + ".");
        }
        int firstDay = Math.max(1, a / 2);
        return exercise("Porównaj dwie wielkości.",
                "W poniedziałek rozwiązano " + firstDay + " zadań, a we wtorek " + (firstDay + b) + ". O ile więcej zadań rozwiązano we wtorek?", difficulty,
                "Odejmij mniejszą liczbę od większej.", answers(String.valueOf(b)),
                (firstDay + b) + " − " + firstDay + " = " + b + ".");
    }

    private GeneratedExercise fractions(int seed, String lesson, int variant, String difficulty, int grade) {
        int d1 = value(seed, 2, grade <= 3 ? 6 : 12);
        int d2 = value(seed / 7 + 17, 2, grade <= 3 ? 6 : 12);
        int n1 = value(seed / 11 + 3, 1, d1 - 1);
        int n2 = value(seed / 13 + 5, 1, d2 - 1);

        if (grade <= 3 || lesson.contains("połow") || lesson.contains("ćwiart") || lesson.contains("zbior")) {
            int denominator = variant % 2 == 0 ? 2 : 4;
            int groups = value(seed, 2, 9);
            int whole = denominator * groups;
            return exercise("Oblicz część liczby.", "Ile wynosi 1/" + denominator + " liczby " + whole + "?", difficulty,
                    "Podziel liczbę przez mianownik.", answers(String.valueOf(groups)),
                    whole + " : " + denominator + " = " + groups + ".");
        }
        if (lesson.contains("porówn") || lesson.contains("compare")) {
            String sign = n1 * d2 > n2 * d1 ? ">" : n1 * d2 < n2 * d1 ? "<" : "=";
            return exercise("Porównaj ułamki.", n1 + "/" + d1 + " ? " + n2 + "/" + d2, difficulty,
                    "Sprowadź ułamki do wspólnego mianownika albo pomnóż na krzyż.", answers(sign),
                    "Porównujemy " + (n1 * d2) + " i " + (n2 * d1) + ", więc właściwy znak to " + sign + ".");
        }
        if (lesson.contains("mnoż") || lesson.contains("dzielen") || lesson.contains("mul-div")) {
            if (variant % 2 == 0) {
                int num = n1 * n2;
                int den = d1 * d2;
                String answer = fraction(num, den);
                return exercise("Pomnóż ułamki i skróć wynik.", n1 + "/" + d1 + " · " + n2 + "/" + d2 + " = ?", difficulty,
                        "Pomnóż licznik przez licznik i mianownik przez mianownik.", answers(answer),
                        n1 + "·" + n2 + "/(" + d1 + "·" + d2 + ") = " + num + "/" + den + " = " + answer + ".");
            }
            int num = n1 * d2;
            int den = d1 * n2;
            String answer = fraction(num, den);
            return exercise("Podziel ułamki i skróć wynik.", n1 + "/" + d1 + " : " + n2 + "/" + d2 + " = ?", difficulty,
                    "Zamień dzielenie na mnożenie przez odwrotność drugiego ułamka.", answers(answer),
                    n1 + "/" + d1 + " · " + d2 + "/" + n2 + " = " + answer + ".");
        }
        if (lesson.contains("skrac") || lesson.contains("rozszer") || lesson.contains("simplify")) {
            int factor = value(seed / 17, 2, 6);
            String answer = fraction(n1, d1);
            return exercise("Skróć ułamek do najprostszej postaci.", (n1 * factor) + "/" + (d1 * factor) + " = ?", difficulty,
                    "Podziel licznik i mianownik przez ten sam wspólny dzielnik.", answers(answer),
                    "Dzielimy licznik i mianownik przez " + factor + ", otrzymując " + answer + ".");
        }
        if (lesson.contains("mieszan") || lesson.contains("niewłaści")) {
            int whole = value(seed, 1, 5);
            int numerator = whole * d1 + n1;
            String answer = whole + " " + fraction(n1, d1);
            return exercise("Zamień ułamek niewłaściwy na liczbę mieszaną.", numerator + "/" + d1 + " = ?", difficulty,
                    "Podziel licznik przez mianownik. Iloraz to część całkowita, a reszta to nowy licznik.", answers(answer),
                    numerator + " : " + d1 + " = " + whole + " reszty " + n1 + ", czyli " + answer + ".");
        }
        int common = lcm(d1, d2);
        int left = n1 * (common / d1);
        int right = n2 * (common / d2);
        boolean subtract = variant % 2 == 1 && left != right;
        if (subtract && left < right) {
            int swap = left; left = right; right = swap;
            int swapN = n1; n1 = n2; n2 = swapN;
            int swapD = d1; d1 = d2; d2 = swapD;
        }
        int resultNum = subtract ? left - right : left + right;
        String answer = fraction(resultNum, common);
        String operator = subtract ? " − " : " + ";
        if (variant % 4 == 2) {
            return exercise("Oblicz łączną część całości.",
                    "Pierwszego dnia przeczytano " + n1 + "/" + d1 + " książki, a drugiego " + n2 + "/" + d2 + ". Jaką część książki przeczytano łącznie?", difficulty,
                    "Dodaj ułamki po sprowadzeniu ich do wspólnego mianownika.", answers(answer),
                    "Wspólny mianownik to " + common + ". Otrzymujemy " + left + "/" + common + " + " + right + "/" + common + " = " + answer + ".");
        }
        if (variant % 4 == 3) {
            return exercise("Oblicz pozostałą część.",
                    "Z odcinka długości " + n1 + "/" + d1 + " m odcięto " + n2 + "/" + d2 + " m. Ile metrów zostało?", difficulty,
                    "Sprowadź ułamki do wspólnego mianownika i odejmij.", answers(answer),
                    "Po rozszerzeniu: " + left + "/" + common + " − " + right + "/" + common + " = " + answer + ".");
        }
        return exercise(subtract ? "Odejmij ułamki." : "Dodaj ułamki.", n1 + "/" + d1 + operator + n2 + "/" + d2 + " = ?", difficulty,
                "Najpierw znajdź wspólny mianownik.", answers(answer),
                "Wspólny mianownik to " + common + ". Po rozszerzeniu otrzymujemy " + left + "/" + common + operator + right + "/" + common + " = " + answer + ".");
    }

    private GeneratedExercise decimals(int seed, String lesson, int variant, String difficulty) {
        BigDecimal a = BigDecimal.valueOf(value(seed, 10, 950), 2);
        BigDecimal b = BigDecimal.valueOf(value(seed / 9 + 7, 5, 500), 2);
        if (lesson.contains("porówn") || lesson.contains("compare")) {
            String sign = a.compareTo(b) > 0 ? ">" : a.compareTo(b) < 0 ? "<" : "=";
            return exercise("Porównaj liczby dziesiętne.", decimal(a) + " ? " + decimal(b), difficulty,
                    "Wyrównaj liczbę miejsc po przecinku, dopisując zera.", answers(sign),
                    "Po wyrównaniu cyfr widać, że właściwy znak to " + sign + ".");
        }
        if (lesson.contains("10") || lesson.contains("100") || lesson.contains("1000") || lesson.contains("powers-ten")) {
            int multiplier = variant % 3 == 0 ? 10 : variant % 3 == 1 ? 100 : 1000;
            BigDecimal result = variant % 2 == 0 ? a.multiply(BigDecimal.valueOf(multiplier)) : a.divide(BigDecimal.valueOf(multiplier));
            String op = variant % 2 == 0 ? " · " : " : ";
            return exercise("Przesuń przecinek we właściwą stronę.", decimal(a) + op + multiplier + " = ?", difficulty,
                    "Przy mnożeniu przecinek przesuwa się w prawo, przy dzieleniu w lewo.", answers(decimal(result)),
                    "Przesuwamy przecinek o " + (String.valueOf(multiplier).length() - 1) + " miejsca i otrzymujemy " + decimal(result) + ".");
        }
        if (lesson.contains("mnoż")) {
            int factor = value(seed / 5, 2, 9);
            BigDecimal result = a.multiply(BigDecimal.valueOf(factor));
            return exercise("Pomnóż liczbę dziesiętną.", decimal(a) + " · " + factor + " = ?", difficulty,
                    "Pomnóż jak liczby naturalne, a potem ustaw przecinek.", answers(decimal(result)),
                    decimal(a) + " · " + factor + " = " + decimal(result) + ".");
        }
        BigDecimal result = variant % 2 == 0 ? a.add(b) : a.max(b).subtract(a.min(b));
        String op = variant % 2 == 0 ? " + " : " − ";
        BigDecimal first = variant % 2 == 0 ? a : a.max(b);
        BigDecimal second = variant % 2 == 0 ? b : a.min(b);
        if (variant % 4 == 2) {
            return exercise("Oblicz koszt zakupów.",
                    "Sok kosztuje " + decimal(first) + " zł, a bułka " + decimal(second) + " zł. Ile kosztują razem?", difficulty,
                    "Dodaj kwoty, zapisując przecinek pod przecinkiem.", answers(decimal(result), decimal(result) + "zł"),
                    decimal(first) + " + " + decimal(second) + " = " + decimal(result) + " zł.");
        }
        if (variant % 4 == 3) {
            return exercise("Oblicz różnicę długości.",
                    "Pierwsza trasa ma " + decimal(first) + " km, a druga " + decimal(second) + " km. O ile kilometrów pierwsza jest dłuższa?", difficulty,
                    "Odejmij mniejszą długość od większej.", answers(decimal(result), decimal(result) + "km"),
                    decimal(first) + " − " + decimal(second) + " = " + decimal(result) + " km.");
        }
        return exercise("Wykonaj działanie na liczbach dziesiętnych.", decimal(first) + op + decimal(second) + " = ?", difficulty,
                "Zapisz przecinek pod przecinkiem.", answers(decimal(result)),
                "Po wyrównaniu miejsc po przecinku otrzymujemy " + decimal(result) + ".");
    }

    private GeneratedExercise percentages(int seed, String lesson, int variant, String difficulty) {
        int[] choices = {10, 20, 25, 40, 50, 75};
        int percent = choices[Math.floorMod(seed + variant, choices.length)];
        int base = value(seed / 7, 2, 20) * 20;
        int part = base * percent / 100;
        if (lesson.contains("jaki") || lesson.contains("what-percent") || lesson.contains("część")) {
            return exercise("Oblicz, jaki to procent.", part + " stanowi ile procent liczby " + base + "?", difficulty,
                    "Podziel część przez całość i pomnóż przez 100%.", answers(percent + "%", String.valueOf(percent)),
                    part + "/" + base + " · 100% = " + percent + "%.");
        }
        if (lesson.contains("podwyż") || lesson.contains("obniż") || lesson.contains("increase") || lesson.contains("całości") || lesson.contains("base")) {
            boolean increase = variant % 2 == 0;
            int change = part;
            int result = increase ? base + change : base - change;
            return exercise(increase ? "Oblicz cenę po podwyżce." : "Oblicz cenę po obniżce.",
                    "Cena " + base + " zł zmieniła się o " + percent + "%. Jaka jest nowa cena po " + (increase ? "podwyżce" : "obniżce") + "?", difficulty,
                    "Najpierw oblicz wartość zmiany, potem ją dodaj albo odejmij.", answers(String.valueOf(result), result + "zł"),
                    percent + "% z " + base + " zł to " + change + " zł. Nowa cena: " + base + (increase ? " + " : " − ") + change + " = " + result + " zł.");
        }
        if (variant % 3 == 1) {
            return exercise("Oblicz część grupy.",
                    "W szkole jest " + base + " uczniów. " + percent + "% z nich bierze udział w konkursie. Ilu to uczniów?", difficulty,
                    "Oblicz wskazany procent liczby wszystkich uczniów.", answers(String.valueOf(part)),
                    percent + "/100 · " + base + " = " + part + ". W konkursie bierze udział " + part + " uczniów.");
        }
        if (variant % 3 == 2) {
            return exercise("Oblicz wartość rabatu.",
                    "Cena wynosi " + base + " zł, a rabat " + percent + "%. Ile złotych wynosi sam rabat?", difficulty,
                    "Policz procent ceny, bez odejmowania go od ceny.", answers(String.valueOf(part), part + "zł"),
                    percent + "% z " + base + " zł to " + part + " zł.");
        }
        return exercise("Oblicz procent danej liczby.", "Ile wynosi " + percent + "% z " + base + "?", difficulty,
                "Zamień procent na ułamek o mianowniku 100.", answers(String.valueOf(part)),
                percent + "/100 · " + base + " = " + part + ".");
    }

    private GeneratedExercise integers(int seed, int variant, String difficulty) {
        int a = value(seed, -25, 25);
        int b = value(seed / 7 + variant * 11, -20, 20);
        if (b == 0) b = 4;
        int mode = variant % 4;
        int result = switch (mode) {
            case 0 -> a + b;
            case 1 -> a - b;
            case 2 -> a * b;
            default -> a;
        };
        if (mode == 3) {
            int dividend = a * b;
            return exercise("Podziel liczby całkowite.", "(" + dividend + ") : (" + b + ") = ?", difficulty,
                    "Najpierw ustal znak wyniku, potem podziel wartości bezwzględne.", answers(String.valueOf(a)),
                    "Znaki ustalamy według reguły mnożenia i dzielenia, a " + Math.abs(dividend) + " : " + Math.abs(b) + " = " + Math.abs(a) + ". Wynik: " + a + ".");
        }
        String op = mode == 0 ? " + " : mode == 1 ? " − " : " · ";
        return exercise("Wykonaj działanie na liczbach całkowitych.", "(" + a + ")" + op + "(" + b + ") = ?", difficulty,
                "Zwróć uwagę na znaki obu liczb.", answers(String.valueOf(result)),
                "Po zastosowaniu reguł działań na liczbach ze znakami otrzymujemy " + result + ".");
    }

    private GeneratedExercise algebra(int seed, String lesson, int variant, String difficulty) {
        int x = value(seed, 2, 12);
        int a = value(seed / 7, 2, 9);
        int b = value(seed / 11 + 3, 1, 15);
        if (lesson.contains("propor")) {
            int c = value(seed / 13, 2, 8);
            int right = a * c;
            return exercise("Rozwiąż proporcję.", "x/" + a + " = " + c + "/1. Ile wynosi x?", difficulty,
                    "W proporcji iloczyny wyrazów po przekątnych są równe.", answers(String.valueOf(right)),
                    "x · 1 = " + a + " · " + c + ", więc x = " + right + ".");
        }
        if (lesson.contains("warto") || lesson.contains("value") || lesson.contains("jednomian") || lesson.contains("sum")) {
            int result = a * x + b;
            return exercise("Oblicz wartość wyrażenia.", "Oblicz " + a + "x + " + b + " dla x = " + x + ".", difficulty,
                    "Wstaw wartość x w miejsce litery, zachowując kolejność działań.", answers(String.valueOf(result)),
                    a + " · " + x + " + " + b + " = " + (a * x) + " + " + b + " = " + result + ".");
        }
        int right = a * x + b;
        return exercise("Rozwiąż równanie.", a + "x + " + b + " = " + right + ". Ile wynosi x?", difficulty,
                "Najpierw odejmij " + b + " po obu stronach, potem podziel przez " + a + ".", answers(String.valueOf(x)),
                a + "x = " + right + " − " + b + " = " + (right - b) + ", więc x = " + (right - b) + " : " + a + " = " + x + ".");
    }

    private GeneratedExercise powersAndRoots(int seed, String lesson, int variant, String difficulty) {
        int base = value(seed, 2, 8);
        int exponent = value(seed / 7, 2, 4);
        if (lesson.contains("pierwiast") || lesson.contains("root")) {
            int root = value(seed, 2, 20);
            return exercise("Oblicz pierwiastek.", "√" + (root * root) + " = ?", difficulty,
                    "Znajdź dodatnią liczbę, której kwadrat daje liczbę pod pierwiastkiem.", answers(String.valueOf(root)),
                    root + "² = " + (root * root) + ", dlatego √" + (root * root) + " = " + root + ".");
        }
        if (lesson.contains("iloczyn") || lesson.contains("iloraz")) {
            int secondExponent = value(seed / 13, 1, 4);
            int resultExponent = exponent + secondExponent;
            return exercise("Zapisz wynik jako jedną potęgę.", base + "^" + exponent + " · " + base + "^" + secondExponent + " = " + base + "^?", difficulty,
                    "Przy mnożeniu potęg o tej samej podstawie dodaj wykładniki.", answers(String.valueOf(resultExponent)),
                    exponent + " + " + secondExponent + " = " + resultExponent + ", więc wynik to " + base + "^" + resultExponent + ".");
        }
        int result = intPower(base, exponent);
        return exercise("Oblicz wartość potęgi.", base + "^" + exponent + " = ?", difficulty,
                "Pomnóż podstawę przez siebie tyle razy, ile wskazuje wykładnik.", answers(String.valueOf(result)),
                base + "^" + exponent + " = " + repeatedProduct(base, exponent) + " = " + result + ".");
    }

    private GeneratedExercise speedDistanceTime(int seed, String lesson, int variant, String difficulty) {
        int speed = value(seed, 3, 15) * 5;
        int time = value(seed / 7, 2, 6);
        int distance = speed * time;
        if (lesson.contains("prędko") || lesson.contains("speed")) {
            String vehicle = variant % 3 == 0 ? "Pociąg" : variant % 3 == 1 ? "Rowerzysta" : "Samochód";
            return exercise("Oblicz prędkość.", vehicle + " pokonał " + distance + " km w " + time + " h. Jaka była średnia prędkość w km/h?", difficulty,
                    "Prędkość to droga podzielona przez czas.", answers(String.valueOf(speed), speed + "km/h"),
                    distance + " km : " + time + " h = " + speed + " km/h.");
        }
        if (lesson.contains("czas") || lesson.contains("time")) {
            return exercise("Oblicz czas podróży.", "Ile godzin potrzeba, aby przy prędkości " + speed + " km/h pokonać " + distance + " km?", difficulty,
                    "Czas to droga podzielona przez prędkość.", answers(String.valueOf(time), time + "h"),
                    distance + " : " + speed + " = " + time + " h.");
        }
        String traveler = variant % 3 == 0 ? "autobus" : variant % 3 == 1 ? "pociąg" : "samochód";
        return exercise("Oblicz drogę.", "Jaką drogę pokona " + traveler + " jadący " + speed + " km/h przez " + time + " h?", difficulty,
                "Droga to prędkość pomnożona przez czas.", answers(String.valueOf(distance), distance + "km"),
                speed + " · " + time + " = " + distance + " km.");
    }

    private GeneratedExercise areas(int seed, String lesson, int variant, String difficulty) {
        int a = value(seed, 3, 18);
        int b = value(seed / 7, 2, 15);
        int h = value(seed / 11, 2, 12);
        if (lesson.contains("trójką") || lesson.contains("triangle")) {
            int base = a * 2;
            int result = base * h / 2;
            if (variant % 3 == 1) {
                return exercise("Wyznacz wysokość trójkąta.", "Pole trójkąta wynosi " + result + " cm², a podstawa " + base + " cm. Oblicz wysokość.", difficulty,
                        "Przekształć wzór P = a · h : 2 do h = 2P : a.", answers(String.valueOf(h), h + "cm"),
                        "h = 2 · " + result + " : " + base + " = " + h + " cm.");
            }
            return exercise("Oblicz pole trójkąta.", "Podstawa ma " + base + " cm, a wysokość " + h + " cm. Ile wynosi pole?", difficulty,
                    "Pomnóż podstawę przez wysokość i podziel przez 2.", answers(String.valueOf(result), result + "cm²"),
                    "P = " + base + " · " + h + " : 2 = " + result + " cm².");
        }
        if (lesson.contains("trapez")) {
            int sum = (a + b) * 2;
            int result = sum * h / 2;
            return exercise("Oblicz pole trapezu.", "Podstawy trapezu mają " + a * 2 + " cm i " + b * 2 + " cm, a wysokość " + h + " cm. Oblicz pole.", difficulty,
                    "Dodaj podstawy, pomnóż przez wysokość i podziel przez 2.", answers(String.valueOf(result), result + "cm²"),
                    "P = (" + a * 2 + " + " + b * 2 + ") · " + h + " : 2 = " + result + " cm².");
        }
        if (lesson.contains("równoleg") || lesson.contains("romb")) {
            int result = a * h;
            return exercise("Oblicz pole równoległoboku.", "Podstawa ma " + a + " cm, a wysokość " + h + " cm. Oblicz pole.", difficulty,
                    "Pole równoległoboku to podstawa razy wysokość.", answers(String.valueOf(result), result + "cm²"),
                    "P = " + a + " · " + h + " = " + result + " cm².");
        }
        int result = a * b;
        if (variant % 3 == 1) {
            return exercise("Wyznacz brakujący bok prostokąta.", "Pole prostokąta wynosi " + result + " cm², a jeden bok ma " + a + " cm. Ile ma drugi bok?", difficulty,
                    "Podziel pole przez długość znanego boku.", answers(String.valueOf(b), b + "cm"),
                    result + " : " + a + " = " + b + " cm.");
        }
        if (variant % 3 == 2) {
            return exercise("Oblicz powierzchnię w sytuacji praktycznej.", "Prostokątna mata ma " + a + " m długości i " + b + " m szerokości. Jaką powierzchnię zajmuje?", difficulty,
                    "Pomnóż długość przez szerokość.", answers(String.valueOf(result), result + "m²"),
                    a + " · " + b + " = " + result + " m².");
        }
        return exercise("Oblicz pole prostokąta.", "Boki prostokąta mają " + a + " cm i " + b + " cm. Oblicz pole.", difficulty,
                "Pomnóż długości dwóch sąsiednich boków.", answers(String.valueOf(result), result + "cm²"),
                "P = " + a + " · " + b + " = " + result + " cm².");
    }

    private GeneratedExercise geometry(int seed, String lesson, int variant, String difficulty) {
        if (lesson.contains("okrąg") || lesson.contains("koło") || lesson.contains("circle")) {
            int radius = value(seed, 2, 12);
            if (lesson.contains("pole") || variant % 2 == 0) {
                int coefficient = radius * radius;
                return exercise("Oblicz pole koła w postaci z π.", "Promień koła ma " + radius + " cm. Podaj pole w postaci aπ.", difficulty,
                        "Użyj wzoru P = πr².", answers(coefficient + "π", coefficient + "pi"),
                        "P = π · " + radius + "² = " + coefficient + "π cm².");
            }
            int coefficient = 2 * radius;
            return exercise("Oblicz długość okręgu w postaci z π.", "Promień okręgu ma " + radius + " cm. Podaj długość w postaci aπ.", difficulty,
                    "Użyj wzoru L = 2πr.", answers(coefficient + "π", coefficient + "pi"),
                    "L = 2 · π · " + radius + " = " + coefficient + "π cm.");
        }
        if (lesson.contains("pitagor") || lesson.contains("special") || lesson.contains("45") || lesson.contains("30")) {
            int[][] triples = {
                    {3, 4, 5}, {5, 12, 13}, {6, 8, 10}, {8, 15, 17},
                    {7, 24, 25}, {9, 12, 15}, {9, 40, 41}, {12, 16, 20},
                    {10, 24, 26}, {12, 35, 37}, {15, 20, 25}, {15, 36, 39},
                    {16, 30, 34}, {20, 21, 29}, {20, 99, 101}
            };
            int[] triple = triples[Math.floorMod(variant, triples.length)];
            return exercise("Zastosuj twierdzenie Pitagorasa.", "Przyprostokątne mają długości " + triple[0] + " i " + triple[1] + ". Oblicz przeciwprostokątną.", difficulty,
                    "Oblicz √(a²+b²).", answers(String.valueOf(triple[2])),
                    "c² = " + triple[0] + "² + " + triple[1] + "² = " + (triple[0] * triple[0] + triple[1] * triple[1]) + ", więc c = " + triple[2] + ".");
        }
        if (lesson.contains("kąt") || lesson.contains("angle") || lesson.contains("trójką")) {
            int first = value(seed, 25, 80);
            int second = value(seed / 7, 25, 80);
            if (first + second >= 170) second = 40;
            int third = 180 - first - second;
            return exercise("Oblicz brakujący kąt trójkąta.", "Dwa kąty mają " + first + "° i " + second + "°. Ile ma trzeci?", difficulty,
                    "Suma kątów w trójkącie wynosi 180°.", answers(String.valueOf(third), third + "°"),
                    "180° − " + first + "° − " + second + "° = " + third + "°.");
        }
        if (lesson.contains("symetri")) {
            String[] shapes = {
                    "kwadrat", "prostokąt niebędący kwadratem", "trójkąt równoboczny", "koło",
                    "trójkąt równoramienny", "trójkąt różnoboczny", "pięciokąt foremny", "sześciokąt foremny",
                    "romb niebędący kwadratem", "równoległobok niebędący prostokątem ani rombem", "deltoid niebędący rombem",
                    "ośmiokąt foremny", "trapez równoramienny niebędący prostokątem", "dziesięciokąt foremny", "siedmiokąt foremny"
            };
            int[] axes = {4, 2, 3, -1, 1, 0, 5, 6, 2, 0, 1, 8, 1, 10, 7};
            int index = Math.floorMod(variant, shapes.length);
            String answer = axes[index] < 0 ? "nieskończenie wiele" : String.valueOf(axes[index]);
            return exercise("Podaj liczbę osi symetrii.", "Ile osi symetrii ma " + shapes[index] + "?", difficulty,
                    "Wyobraź sobie składanie figury na dwie pasujące części.", answers(answer, axes[index] < 0 ? "nieskończenie" : answer),
                    shapes[index] + " ma " + answer + " osi symetrii.");
        }
        int a = value(seed, 3, 20);
        int b = value(seed / 7, 2, 15);
        int perimeter = 2 * a + 2 * b;
        return exercise("Oblicz obwód prostokąta.", "Boki mają " + a + " cm i " + b + " cm. Ile wynosi obwód?", difficulty,
                "Dodaj długości wszystkich czterech boków.", answers(String.valueOf(perimeter), perimeter + "cm"),
                "O = 2 · " + a + " + 2 · " + b + " = " + perimeter + " cm.");
    }

    private GeneratedExercise solids(int seed, String lesson, int variant, String difficulty) {
        int a = value(seed, 2, 10);
        int b = value(seed / 7, 2, 9);
        int h = value(seed / 11, 2, 8);
        if (lesson.contains("ostrosł") || lesson.contains("pyramid")) {
            int baseArea = a * b * 3;
            int volume = baseArea * h / 3;
            return exercise("Oblicz objętość ostrosłupa.", "Pole podstawy wynosi " + baseArea + " cm², a wysokość " + h + " cm. Oblicz objętość.", difficulty,
                    "Objętość ostrosłupa to 1/3 pola podstawy razy wysokość.", answers(String.valueOf(volume), volume + "cm³"),
                    "V = 1/3 · " + baseArea + " · " + h + " = " + volume + " cm³.");
        }
        if (lesson.contains("pole powierzch") || lesson.contains("surface") || lesson.contains("siatk")) {
            int surface = 2 * (a * b + a * h + b * h);
            return exercise("Oblicz pole powierzchni prostopadłościanu.", "Krawędzie mają " + a + " cm, " + b + " cm i " + h + " cm. Oblicz pole powierzchni.", difficulty,
                    "Dodaj pola trzech różnych ścian i pomnóż sumę przez 2.", answers(String.valueOf(surface), surface + "cm²"),
                    "P = 2(" + a + "·" + b + " + " + a + "·" + h + " + " + b + "·" + h + ") = " + surface + " cm².");
        }
        if (lesson.contains("opis") || lesson.contains("element") || lesson.contains("przykład")) {
            String[] question = {
                    "Ile ścian ma sześcian?", "Ile krawędzi ma sześcian?", "Ile wierzchołków ma sześcian?",
                    "Ile ścian ma prostopadłościan?", "Ile krawędzi ma prostopadłościan?", "Ile wierzchołków ma prostopadłościan?",
                    "Ile ścian ma graniastosłup trójkątny?", "Ile krawędzi ma graniastosłup trójkątny?", "Ile wierzchołków ma graniastosłup trójkątny?",
                    "Ile ścian ma graniastosłup pięciokątny?", "Ile krawędzi ma graniastosłup pięciokątny?", "Ile wierzchołków ma graniastosłup pięciokątny?",
                    "Ile ścian ma graniastosłup sześciokątny?", "Ile krawędzi ma graniastosłup sześciokątny?", "Ile wierzchołków ma graniastosłup sześciokątny?"
            };
            String[] answer = {"6", "12", "8", "6", "12", "8", "5", "9", "6", "7", "15", "10", "8", "18", "12"};
            int index = Math.floorMod(variant, question.length);
            return exercise("Rozpoznaj elementy bryły.", question[index], difficulty,
                    "Wyobraź sobie model sześcianu i policz wskazane elementy.", answers(answer[index]),
                    "Po policzeniu wskazanych elementów bryły otrzymujemy " + answer[index] + ".");
        }
        int volume = a * b * h;
        if (variant % 3 == 1) {
            int baseArea = a * b;
            return exercise("Wyznacz wysokość prostopadłościanu.", "Objętość wynosi " + volume + " cm³, a pole podstawy " + baseArea + " cm². Oblicz wysokość.", difficulty,
                    "Podziel objętość przez pole podstawy.", answers(String.valueOf(h), h + "cm"),
                    volume + " : " + baseArea + " = " + h + " cm.");
        }
        if (variant % 3 == 2) {
            return exercise("Oblicz pojemność pudełka.", "Pudełko ma wymiary " + a + " cm × " + b + " cm × " + h + " cm. Ile cm³ mieści?", difficulty,
                    "Pomnóż trzy wymiary pudełka.", answers(String.valueOf(volume), volume + "cm³"),
                    a + " · " + b + " · " + h + " = " + volume + " cm³.");
        }
        return exercise("Oblicz objętość prostopadłościanu.", "Wymiary wynoszą " + a + " cm, " + b + " cm i " + h + " cm. Oblicz objętość.", difficulty,
                "Pomnóż długość, szerokość i wysokość.", answers(String.valueOf(volume), volume + "cm³"),
                "V = " + a + " · " + b + " · " + h + " = " + volume + " cm³.");
    }

    private GeneratedExercise measurements(int seed, String lesson, int variant, String difficulty, int grade) {
        if (lesson.contains("zegar") || lesson.contains("godzin") || lesson.contains("czas") || lesson.contains("clock")) {
            int startHour = value(seed, 7, 16);
            int duration = value(seed / 7, 1, 5) * 30;
            int endMinutes = startHour * 60 + duration;
            String end = String.format(Locale.ROOT, "%d:%02d", endMinutes / 60, endMinutes % 60);
            return exercise("Oblicz godzinę zakończenia.", "Zajęcia zaczęły się o " + startHour + ":00 i trwały " + duration + " minut. O której się skończyły?", difficulty,
                    "Zamień czas trwania na godziny i minuty.", answers(end, end.replace(':', '.')),
                    startHour + ":00 + " + duration + " min = " + end + ".");
        }
        if (lesson.contains("pienią") || lesson.contains("monet") || lesson.contains("złot") || lesson.contains("money")) {
            int price = value(seed, 5, grade <= 3 ? 45 : 180);
            int paid = ((price / 10) + 2) * 10;
            int change = paid - price;
            return exercise("Oblicz resztę z zakupów.", "Produkt kosztuje " + price + " zł. Zapłacono " + paid + " zł. Ile wynosi reszta?", difficulty,
                    "Od wpłaconej kwoty odejmij cenę.", answers(String.valueOf(change), change + "zł"),
                    paid + " − " + price + " = " + change + " zł.");
        }
        if (lesson.contains("temperatur")) {
            int morning = value(seed, -10, 12);
            int rise = value(seed / 7, 2, 12);
            int afternoon = morning + rise;
            return exercise("Oblicz zmianę temperatury.", "Rano było " + morning + "°C, a temperatura wzrosła o " + rise + "°C. Ile było później?", difficulty,
                    "Do temperatury początkowej dodaj wzrost.", answers(String.valueOf(afternoon), afternoon + "°C"),
                    morning + " + " + rise + " = " + afternoon + "°C.");
        }
        if (lesson.contains("masa") || lesson.contains("kilogram")) {
            int kilograms = value(seed, 2, 25);
            if (variant % 2 == 1) {
                return exercise("Zamień jednostki masy.", (kilograms * 1000) + " g to ile kilogramów?", difficulty,
                        "1000 g = 1 kg, więc podziel przez 1000.", answers(String.valueOf(kilograms), kilograms + "kg"),
                        (kilograms * 1000) + " : 1000 = " + kilograms + " kg.");
            }
            return exercise("Zamień jednostki masy.", kilograms + " kg to ile gramów?", difficulty,
                    "1 kg = 1000 g.", answers(String.valueOf(kilograms * 1000), kilograms * 1000 + "g"),
                    kilograms + " · 1000 = " + (kilograms * 1000) + " g.");
        }
        if (lesson.contains("litr") || lesson.contains("pojem")) {
            int liters = value(seed, 2, 20);
            if (variant % 2 == 1) {
                return exercise("Zamień jednostki pojemności.", (liters * 1000) + " ml to ile litrów?", difficulty,
                        "1000 ml = 1 l, więc podziel przez 1000.", answers(String.valueOf(liters), liters + "l"),
                        (liters * 1000) + " : 1000 = " + liters + " l.");
            }
            return exercise("Zamień jednostki pojemności.", liters + " l to ile mililitrów?", difficulty,
                    "1 l = 1000 ml.", answers(String.valueOf(liters * 1000), liters * 1000 + "ml"),
                    liters + " · 1000 = " + (liters * 1000) + " ml.");
        }
        int meters = value(seed, 2, 90);
        if (variant % 2 == 1) {
            return exercise("Zamień jednostki długości.", (meters * 100) + " cm to ile metrów?", difficulty,
                    "100 cm = 1 m, więc podziel przez 100.", answers(String.valueOf(meters), meters + "m"),
                    (meters * 100) + " : 100 = " + meters + " m.");
        }
        return exercise("Zamień jednostki długości.", meters + " m to ile centymetrów?", difficulty,
                "1 m = 100 cm.", answers(String.valueOf(meters * 100), meters * 100 + "cm"),
                meters + " · 100 = " + (meters * 100) + " cm.");
    }

    private GeneratedExercise dataAndProbability(int seed, String lesson, int variant, String difficulty, int grade) {
        if (lesson.contains("prawdop") || lesson.contains("losow") || lesson.contains("możliwo")) {
            int favorable = value(seed, 1, 5);
            int total = favorable + value(seed / 7, 2, 7);
            String answer = fraction(favorable, total);
            return exercise("Oblicz prawdopodobieństwo.", "W pudełku jest " + total + " kul, w tym " + favorable + " czerwonych. Jakie jest prawdopodobieństwo wylosowania czerwonej kuli?", difficulty,
                    "Podziel liczbę wyników sprzyjających przez liczbę wszystkich wyników.", answers(answer),
                    "P = " + favorable + "/" + total + " = " + answer + ".");
        }
        if (lesson.contains("średni") || lesson.contains("mean")) {
            int base = value(seed, 3, 20);
            int[] values = {base - 2, base, base + 1, base + 1};
            return exercise("Oblicz średnią arytmetyczną.", "Oblicz średnią liczb: " + values[0] + ", " + values[1] + ", " + values[2] + ", " + values[3] + ".", difficulty,
                    "Dodaj wszystkie liczby i podziel sumę przez ich liczbę.", answers(String.valueOf(base)),
                    "Suma wynosi " + (base * 4) + ", a " + (base * 4) + " : 4 = " + base + ".");
        }
        if (lesson.contains("ciąg") || lesson.contains("rytm") || lesson.contains("pattern")) {
            int start = value(seed, 1, grade <= 3 ? 20 : 100);
            int step = value(seed / 7, 2, 12);
            return exercise("Uzupełnij ciąg według reguły.", start + ", " + (start + step) + ", " + (start + 2 * step) + ", " + (start + 3 * step) + ", ?", difficulty,
                    "Oblicz różnicę między sąsiednimi wyrazami.", answers(String.valueOf(start + 4 * step)),
                    "Każdy wyraz zwiększa się o " + step + ", więc następny to " + (start + 4 * step) + ".");
        }
        int a = value(seed, 3, 20);
        int b = value(seed / 5, 3, 20);
        int c = value(seed / 11, 3, 20);
        return exercise("Odczytaj i podsumuj dane.", "W tabeli zapisano wartości " + a + ", " + b + " i " + c + ". Ile wynosi ich suma?", difficulty,
                "Dodaj wszystkie odczytane wartości.", answers(String.valueOf(a + b + c)),
                a + " + " + b + " + " + c + " = " + (a + b + c) + ".");
    }

    private GeneratedExercise naturalProperties(int seed, String lesson, int variant, String difficulty) {
        int a = value(seed, 2, 20);
        int b = value(seed / 7, 2, 15);
        if (lesson.contains("nwd")) {
            int factor = value(seed / 11, 2, 8);
            int first = a * factor;
            int second = b * factor;
            int result = gcd(first, second);
            return exercise("Oblicz największy wspólny dzielnik.", "NWD(" + first + ", " + second + ") = ?", difficulty,
                    "Rozłóż liczby na czynniki pierwsze albo wypisz ich dzielniki.", answers(String.valueOf(result)),
                    "Największym wspólnym dzielnikiem obu liczb jest " + result + ".");
        }
        if (lesson.contains("nww")) {
            int result = lcm(a, b);
            return exercise("Oblicz najmniejszą wspólną wielokrotność.", "NWW(" + a + ", " + b + ") = ?", difficulty,
                    "Wypisz kolejne wielokrotności albo użyj rozkładu na czynniki.", answers(String.valueOf(result)),
                    "Pierwsza wspólna wielokrotność to " + result + ".");
        }
        if (lesson.contains("podzielno")) {
            int divisor = variant % 3 == 0 ? 2 : variant % 3 == 1 ? 3 : 5;
            int number = divisor * value(seed, 3, 40);
            return exercise("Sprawdź podzielność.", "Czy liczba " + number + " jest podzielna przez " + divisor + "? Wpisz tak albo nie.", difficulty,
                    "Zastosuj odpowiednią cechę podzielności.", answers("tak"),
                    number + " : " + divisor + " = " + (number / divisor) + ", więc odpowiedź brzmi: tak.");
        }
        if (lesson.contains("pierwsz")) {
            int[] primes = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29};
            int prime = primes[Math.floorMod(seed, primes.length)];
            return exercise("Rozpoznaj liczbę pierwszą.", "Czy " + prime + " jest liczbą pierwszą? Wpisz tak albo nie.", difficulty,
                    "Liczba pierwsza ma dokładnie dwa dodatnie dzielniki.", answers("tak"),
                    prime + " ma tylko dzielniki 1 i " + prime + ", więc jest liczbą pierwszą.");
        }
        int number = a * b;
        return exercise("Znajdź wielokrotność.", "Podaj najmniejszą dodatnią wielokrotność liczby " + a + " większą od " + (number - 1) + ".", difficulty,
                "Wypisuj kolejne iloczyny liczby " + a + ".", answers(String.valueOf(number)),
                a + " · " + b + " = " + number + ", więc szukana wielokrotność to " + number + ".");
    }

    private GeneratedExercise applications(int seed, String lesson, int variant, String difficulty) {
        if (lesson.contains("vat") || lesson.contains("podat")) {
            int net = value(seed, 2, 20) * 100;
            int vat = 23;
            int gross = net + net * vat / 100;
            return exercise("Oblicz cenę brutto.", "Cena netto wynosi " + net + " zł, a VAT " + vat + "%. Ile wynosi cena brutto?", difficulty,
                    "Do ceny netto dodaj wartość podatku VAT.", answers(String.valueOf(gross), gross + "zł"),
                    "VAT: " + net + " · 23% = " + (gross - net) + " zł. Brutto: " + net + " + " + (gross - net) + " = " + gross + " zł.");
        }
        if (lesson.contains("bank") || lesson.contains("lokat")) {
            int capital = value(seed, 2, 20) * 100;
            int rate = value(seed / 7, 2, 8);
            int interest = capital * rate / 100;
            return exercise("Oblicz odsetki po roku.", "Wpłacono " + capital + " zł na lokatę oprocentowaną " + rate + "% rocznie. Ile wyniosą odsetki bez podatku?", difficulty,
                    "Oblicz podany procent kapitału.", answers(String.valueOf(interest), interest + "zł"),
                    rate + "% z " + capital + " zł to " + interest + " zł.");
        }
        if (lesson.contains("proporcjonal")) {
            int ratioA = value(seed, 2, 7);
            int ratioB = value(seed / 7, 2, 7);
            int unit = value(seed / 11, 10, 40);
            int whole = (ratioA + ratioB) * unit;
            int first = ratioA * unit;
            return exercise("Wykonaj podział proporcjonalny.", "Podziel " + whole + " w stosunku " + ratioA + ":" + ratioB + ". Ile wynosi pierwsza część?", difficulty,
                    "Dodaj liczby stosunku, znajdź wartość jednej części i pomnóż.", answers(String.valueOf(first)),
                    "Jedna część to " + whole + " : " + (ratioA + ratioB) + " = " + unit + ". Pierwsza część: " + ratioA + " · " + unit + " = " + first + ".");
        }
        return percentages(seed, lesson, variant, difficulty);
    }

    private GeneratedExercise roman(int seed, int variant, String difficulty) {
        int number = value(seed, 1, 399);
        String roman = toRoman(number);
        if (variant % 2 == 0) {
            return exercise("Zapisz liczbę cyframi rzymskimi.", "Zapisz liczbę " + number + " w systemie rzymskim.", difficulty,
                    "Korzystaj ze znaków I=1, V=5, X=10, L=50, C=100.", answers(roman),
                    "Rozkładamy liczbę na wartości znaków rzymskich: " + number + " = " + roman + ".");
        }
        return exercise("Odczytaj liczbę rzymską.", "Jaką liczbę oznacza zapis " + roman + "?", difficulty,
                "Mniejszy znak przed większym oznacza odejmowanie.", answers(String.valueOf(number)),
                roman + " oznacza liczbę " + number + ".");
    }

    private GeneratedExercise exercise(String instruction, String question, String difficulty, String hint, Set<String> answers, String explanation) {
        return new GeneratedExercise(instruction, question, difficulty, hint, answers, explanation);
    }

    private Set<String> answers(String... values) {
        return new LinkedHashSet<>(Arrays.asList(values));
    }

    private int value(int seed, int min, int max) {
        if (max <= min) return min;
        return min + Math.floorMod(seed, max - min + 1);
    }

    private int gcd(int a, int b) {
        a = Math.abs(a);
        b = Math.abs(b);
        while (b != 0) {
            int temp = a % b;
            a = b;
            b = temp;
        }
        return a == 0 ? 1 : a;
    }

    private int lcm(int a, int b) {
        return Math.abs(a / gcd(a, b) * b);
    }

    private String fraction(int numerator, int denominator) {
        int divisor = gcd(numerator, denominator);
        return (numerator / divisor) + "/" + (denominator / divisor);
    }

    private String decimal(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private int intPower(int base, int exponent) {
        int result = 1;
        for (int i = 0; i < exponent; i++) result *= base;
        return result;
    }

    private String repeatedProduct(int base, int exponent) {
        String[] values = new String[exponent];
        Arrays.fill(values, String.valueOf(base));
        return String.join(" · ", values);
    }

    private String placeName(int place) {
        return switch (place) {
            case 10 -> "dziesiątek";
            case 100 -> "setek";
            case 1000 -> "tysięcy";
            default -> "jedności";
        };
    }

    private String toRoman(int number) {
        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] symbols = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            while (number >= values[i]) {
                result.append(symbols[i]);
                number -= values[i];
            }
        }
        return result.toString();
    }

    record GeneratedExercise(
            String instruction,
            String question,
            String difficulty,
            String hint,
            Set<String> acceptedAnswers,
            String explanation
    ) {
    }
}
