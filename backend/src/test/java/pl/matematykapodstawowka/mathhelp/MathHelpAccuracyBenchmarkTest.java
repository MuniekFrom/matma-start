package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Stały benchmark regresji dla asystenta. Łączy realistyczne zadania z podręczników
 * z wariantami liczbowymi, aby zmiana reguły nie poprawiała jednego przykładu kosztem innych.
 */
class MathHelpAccuracyBenchmarkTest {
    private final MathProblemSolver solver = new MathProblemSolver();
    private final MathHelpSafetyValidator validator = new MathHelpSafetyValidator();

    @Test
    void keepsVerifiedAccuracyAcrossGradesOneToEight() {
        List<BenchmarkCase> cases = benchmarkCases();
        List<String> unsupported = new ArrayList<>();
        List<String> wrong = new ArrayList<>();

        for (BenchmarkCase testCase : cases) {
            MathHelpSolution result = validator.verify(testCase.question(), solver.solve(testCase.question()));
            if (!result.supported()) {
                unsupported.add(label(testCase) + " -> nierozpoznane");
            } else if (!normalize(result.answer()).equals(normalize(testCase.expectedAnswer()))) {
                wrong.add(label(testCase) + " -> oczekiwano „" + testCase.expectedAnswer()
                        + "”, otrzymano „" + result.answer() + "”");
            }
        }

        assertThat(cases).hasSizeGreaterThanOrEqualTo(250);
        for (int grade = 1; grade <= 8; grade++) {
            int checkedGrade = grade;
            assertThat(cases.stream().filter(item -> item.grade() == checkedGrade).count())
                    .as("liczba przypadków dla klasy " + grade)
                    .isGreaterThanOrEqualTo(25);
        }

        double recognition = (cases.size() - unsupported.size()) / (double) cases.size();
        double accuracy = (cases.size() - unsupported.size() - wrong.size()) / (double) cases.size();
        String report = report(cases.size(), recognition, accuracy, unsupported, wrong);

        assertThat(recognition).as(report).isEqualTo(1.0);
        assertThat(accuracy).as(report).isEqualTo(1.0);
    }

    private List<BenchmarkCase> benchmarkCases() {
        List<BenchmarkCase> cases = new ArrayList<>(curatedCases());

        for (int i = 1; i <= 25; i++) {
            int stickers = 8 + i;
            int received = 2 + i % 7;
            cases.add(c(1, "dodawanie w treści",
                    "Zosia miała " + stickers + " naklejek i dostała " + received + ". Ile ma teraz?",
                    Integer.toString(stickers + received)));

            int left = 2 + i % 8;
            int right = 3 + i % 7;
            cases.add(c(2, "mnożenie",
                    "Oblicz iloczyn liczb " + left + " i " + right + ".",
                    Integer.toString(left * right)));

            int packs = 2 + i % 6;
            int inPack = 3 + i % 8;
            int extra = 1 + i % 5;
            cases.add(c(3, "zadanie wieloetapowe",
                    "Mama kupiła " + packs + " paczki po " + inPack + " jogurtów i " + extra
                            + " pojedyncze jogurty. Ile kupiła razem?",
                    Integer.toString(packs * inPack + extra)));

            int value = 1025 + i * 137;
            int rounded = BigDecimal.valueOf(value).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100)).intValue();
            cases.add(c(4, "zaokrąglanie",
                    "Zaokrąglij " + value + " do setek.",
                    Integer.toString(rounded)));

            int percent = switch (i % 4) { case 0 -> 10; case 1 -> 20; case 2 -> 25; default -> 50; };
            int number = 40 + i * 20;
            cases.add(c(5, "procent liczby",
                    "Ile to " + percent + "% z liczby " + number + "?",
                    format(BigDecimal.valueOf(number).multiply(BigDecimal.valueOf(percent))
                            .divide(BigDecimal.valueOf(100)))));

            int add = 2 + i % 12;
            int solution = 3 + i;
            cases.add(c(6, "równanie liniowe",
                    "Rozwiąż równanie x + " + add + " = " + (solution + add) + ".",
                    "x = " + solution));

            int base = 4 + i % 9;
            int height = 2 * (2 + i % 6);
            cases.add(c(7, "pole trójkąta",
                    "Oblicz pole trójkąta o podstawie " + base + " cm i wysokości " + height + " cm.",
                    Integer.toString(base * height / 2)));

            int[][] triples = {{3, 4, 5}, {5, 12, 13}, {6, 8, 10}, {8, 15, 17}, {9, 12, 15}};
            int[] triple = triples[i % triples.length];
            cases.add(c(8, "twierdzenie Pitagorasa",
                    "Oblicz przeciwprostokątną trójkąta prostokątnego o przyprostokątnych "
                            + triple[0] + " i " + triple[1] + ".",
                    Integer.toString(triple[2])));
        }
        return cases;
    }

    private List<BenchmarkCase> curatedCases() {
        return List.of(
                c(1, "odejmowanie", "Marek miał 19 kasztanów i oddał 6. Ile mu zostało?", "13"),
                c(1, "dodawanie", "Kasia miała 18 naklejek i dostała 7. Ile ma teraz?", "25"),
                c(1, "pieniądze", "Płacisz 20 zł za zakupy kosztujące 13 zł 40 gr. Ile reszty otrzymasz?", "6 zł 60 gr"),
                c(1, "czas", "Film zaczął się o godzinie 14:35 i trwał 50 minut. O której się zakończył?", "15:25"),
                c(1, "porównanie", "Ola ma 24 naklejki, a Jan 17. O ile więcej ma Ola?", "7"),
                c(1, "liczba przeciwna", "Podaj liczbę przeciwną do -12", "12"),
                c(1, "wartość bezwzględna", "Oblicz wartość bezwzględną liczby -17", "17"),
                c(1, "miejsce cyfry", "Jaką wartość ma cyfra 5 w liczbie 4582?", "500"),

                c(2, "dzielenie z resztą", "Podziel 157 przez 12 z resztą", "13 r. 1"),
                c(2, "równe grupy", "W 6 pudełkach jest po 8 kredek. Rozdano 11 kredek. Ile zostało?", "37"),
                c(2, "porównanie ilorazowe", "Na jednej półce są 24 książki, a na drugiej 6. Ile razy więcej jest na pierwszej?", "4"),
                c(2, "jednostki długości", "Zamień: 3 km to m", "3000 m"),
                c(2, "jednostki masy", "Zamień: 2500 g to kg", "2,5 kg"),
                c(2, "jednostki czasu", "Zamień: 2 h to min", "120 min"),
                c(2, "monety", "Oblicz razem: 2 zł 80 gr + 3 zł 50 gr", "6 zł 30 gr"),
                c(2, "temperatura", "Temperatura wynosiła -3°C i wzrosła o 8°C. Ile wynosi teraz?", "5°C"),

                c(3, "wydatki", "Kasia miała 80 zł. Wydała 24 zł na książkę i 17 zł na zeszyty. Ile jej zostało?", "39"),
                c(3, "wiek", "Ola ma 11 lat, a Jan jest od niej o 3 lata starszy. Ile lat ma Jan?", "14 lat"),
                c(3, "wiek i suma", "Ania i Bartek mają razem 26 lat. Ania jest o 4 lata starsza od Bartka. Ile lat ma Bartek?", "11 lat"),
                c(3, "zegar", "Zajęcia trwały od 08:35 do 10:05. Ile czasu trwały?", "1 godz. 30 min"),
                c(3, "prostokąt", "Prostokąt ma boki 6 cm i 4 cm. Oblicz pole.", "24"),
                c(3, "kwadrat", "Oblicz obwód kwadratu o boku 7 cm.", "28"),
                c(3, "reszta", "Zakup kosztuje 34,70 zł. Zapłacono 50 zł. Ile wynosi reszta?", "15,30 zł"),
                c(3, "objętość płynów", "Zapisz 3 l 250 ml w litrach", "3,25 l"),

                c(4, "monety i zakup", "Zosia dostała od mamy 3 monety po 1 zł i 2 monety po 2 zł. Czy wystarczy jej pieniędzy na kredki, które kosztują 8 zł?", "Nie. Ma łącznie 7 zł, więc brakuje 1 zł."),
                c(4, "liczby rzymskie", "MCMXCV ile to w liczbie? To jest rzymski zapis.", "1995"),
                c(4, "liczby rzymskie", "Zapisz liczbę 49 znakami rzymskimi.", "XLIX"),
                c(4, "NWD", "Oblicz NWD liczb 36 i 48", "12"),
                c(4, "NWW", "Oblicz NWW liczb 12 i 18", "36"),
                c(4, "dzielniki", "Wypisz wszystkie dzielniki liczby 12", "1, 2, 3, 4, 6, 12"),
                c(4, "liczba pierwsza", "Czy 97 jest liczbą pierwszą?", "tak"),
                c(4, "ułamek niewłaściwy", "Zamień 2 3/4 na ułamek niewłaściwy", "11/4"),
                c(4, "liczba mieszana", "Zamień 17/5 na liczbę mieszaną", "3 2/5"),

                c(5, "ułamek dziesiętny", "Zamień 0,375 na ułamek zwykły", "3/8"),
                c(5, "porównanie ułamków", "Porównaj 3/4 i 5/8", "3/4 > 5/8"),
                c(5, "procent", "Zamień 3/5 na procent", "60%"),
                c(5, "procent odwrotny", "20% pewnej liczby wynosi 30", "150"),
                c(5, "średnia", "Średnia pięciu liczb wynosi 14. Jaka jest ich suma?", "70"),
                c(5, "część całości", "W zbiorniku było 120 l wody. Zużyto 1/4. Ile zostało?", "90 l"),
                c(5, "brakująca część całości", "Ania przeczytała książkę, która miała 116 stron, w ciągu trzech dni. Pierwszego dnia przeczytała 36 stron, drugiego - 48 stron. Jaką część całej książki przeczytała trzeciego dnia?", "8/29"),
                c(5, "skala", "Na mapie w skali 1:50000 odległość wynosi 4 cm. Ile to w terenie rzeczywistym?", "2 km"),
                c(5, "pole trapezu", "Trapez ma podstawy 8 cm i 12 cm oraz wysokość 5 cm. Oblicz pole", "50"),

                c(6, "równanie", "Rozwiąż równanie 5x + 3 = 2x + 18", "x = 5"),
                c(6, "proporcja", "Rozwiąż proporcję 3/5 = x/20", "x = 12"),
                c(6, "stosunek", "Podziel 560 zł w stosunku 3:5. Podaj mniejszą część.", "210 zł"),
                c(6, "prędkość", "Rowerzysta przejechał drogę 120 km w czasie 4 h. Oblicz prędkość.", "30 km/h"),
                c(6, "pole koła", "Oblicz pole koła o promieniu 5 cm. Podaj wynik z pi.", "25π"),
                c(6, "objętość", "Oblicz objętość prostopadłościanu o wymiarach 3 cm, 4 cm i 5 cm.", "60"),
                c(6, "mediana", "Oblicz medianę liczb 2, 5, 7, 9, 12.", "7"),
                c(6, "ciąg", "Uzupełnij ciąg: 5, 9, 13, 17, ?", "21"),

                c(7, "podwyżka", "Po podwyżce o 20% cena wynosi 600 zł. Jaka była wcześniej?", "500 zł"),
                c(7, "VAT", "Cena netto wynosi 200 zł, VAT to 23%. Oblicz cenę brutto", "246 zł"),
                c(7, "punkty procentowe", "Wynik wzrósł z 20% do 35%. O ile punktów procentowych?", "15 p.p."),
                c(7, "wyrażenie", "Oblicz wartość wyrażenia 3x + 5 dla x = 4", "17"),
                c(7, "redukcja wyrazów", "Uprość wyrażenie 3x + 5x - 2 + 7", "8x + 5"),
                c(7, "pierwiastki", "Uprość √108", "6√3"),
                c(7, "notacja wykładnicza", "Zapisz 4500000 w notacji wykładniczej", "4,5 · 10^6"),
                c(7, "częstość", "Spośród 20 uczniów 8 wybrało autobus. Jaki procent uczniów go wybrał?", "40%"),

                c(8, "kąty", "W trójkącie kąty mają 45° i 65°. Oblicz trzeci kąt", "70°"),
                c(8, "nierówność trójkąta", "Czy boki 4, 6 i 9 mogą tworzyć trójkąt?", "Tak"),
                c(8, "trójkąt szczególny", "W trójkącie 45°-45°-90° przyprostokątna ma 7 cm. Oblicz przeciwprostokątną.", "7√2"),
                c(8, "układ współrzędnych", "Oblicz odległość punktów A(1, 2) i B(4, 6)", "5"),
                c(8, "prawdopodobieństwo", "Jakie jest prawdopodobieństwo wyrzucenia liczby parzystej w rzucie kostką?", "1/2"),
                c(8, "prawdopodobieństwo złożone", "Jakie jest prawdopodobieństwo otrzymania sumy 7 w dwóch rzutach kostką?", "1/6"),
                c(8, "graniastosłup", "Ile krawędzi ma graniastosłup pięciokątny?", "15"),
                c(8, "wielokąt", "Oblicz sumę kątów wewnętrznych ośmiokąta", "1080°")
        );
    }

    private static BenchmarkCase c(int grade, String family, String question, String expectedAnswer) {
        return new BenchmarkCase(grade, family, question, expectedAnswer);
    }

    private static String label(BenchmarkCase testCase) {
        return "klasa " + testCase.grade() + " / " + testCase.family() + ": " + testCase.question();
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replace(',', '.').replaceAll("\\s+", "").trim();
    }

    private static String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static String report(
            int total,
            double recognition,
            double accuracy,
            List<String> unsupported,
            List<String> wrong
    ) {
        List<String> details = new ArrayList<>();
        details.addAll(unsupported);
        details.addAll(wrong);
        String examples = details.stream().limit(15).reduce("", (left, right) -> left + "\n- " + right);
        return "Benchmark: " + total + " zadań, rozpoznawanie=" + Math.round(recognition * 10000) / 100.0
                + "%, poprawność=" + Math.round(accuracy * 10000) / 100.0 + "%" + examples;
    }

    private record BenchmarkCase(int grade, String family, String question, String expectedAnswer) {}
}
