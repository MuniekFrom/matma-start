package pl.matematykapodstawowka.curriculum;

import org.springframework.stereotype.Component;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonKeyTerm;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
class RichLessonContentFactory {

    GeneratedEnrichment create(LessonEntity lesson) {
        String text = (lesson.getTopicId() + " " + lesson.getTitle() + " " + lesson.getIntroduction())
                .toLowerCase(Locale.ROOT);
        List<String> prerequisites = new ArrayList<>(gradePrerequisites(lesson.getGradeNumber()));

        if (containsAny(text, "rzyms", "roman")) {
            prerequisites.add("Porównywanie i dodawanie liczb naturalnych.");
            return content(
                    prerequisites,
                    "Liczby rzymskie zapisujemy znakami o ustalonych wartościach: I = 1, V = 5, X = 10, L = 50, C = 100, D = 500 i M = 1000. Zwykle wartości stojące obok siebie dodajemy. Gdy mniejszy znak znajduje się przed większym, jego wartość odejmujemy, na przykład IV = 5 − 1 = 4.",
                    terms(
                            "znak rzymski", "Litera używana do zapisywania liczby w systemie rzymskim.",
                            "zasada dodawania", "Mniejszy lub równy znak po większym dodajemy do wyniku.",
                            "para odejmująca", "Dozwolony zapis, w którym mniejszy znak przed większym oznacza odejmowanie, np. IX = 9."
                    ),
                    "Zapis rzymski spotkasz na tarczach zegarów, numerach rozdziałów, oznaczeniach wieków oraz imionach władców.",
                    "Każdy znak ma stałą wartość. Odczyt polega więc na kontrolowanym dodawaniu albo odejmowaniu sąsiednich wartości.",
                    "Jaką wartość ma zapis XIV?",
                    "X = 10, IV = 4, dlatego XIV = 10 + 4 = 14."
            );
        }

        if (containsAny(text, "ułam", "fraction")) {
            prerequisites.add("Sprawne mnożenie i dzielenie liczb naturalnych.");
            return content(
                    prerequisites,
                    "Ułamek opisuje, ile równych części całości bierzemy. Mianownik informuje, na ile równych części podzielono całość, a licznik — ile z nich wybrano. Przed wykonaniem działania warto ustalić, czy ułamki opisują części tej samej wielkości, czyli czy mają wspólny mianownik.",
                    terms(
                            "licznik", "Liczba nad kreską ułamkową — mówi, ile części bierzemy.",
                            "mianownik", "Liczba pod kreską — mówi, na ile równych części podzielono całość.",
                            "ułamek równoważny", "Ułamek o tej samej wartości, ale zapisany innym licznikiem i mianownikiem."
                    ),
                    "Ułamki wykorzystujemy przy dzieleniu pizzy, odmierzaniu składników, określaniu części godziny i porównywaniu długości.",
                    "Rozszerzenie ułamka mnoży licznik i mianownik przez tę samą liczbę, więc nie zmienia jego wartości. Dzięki temu możemy porównywać i dodawać części tej samej wielkości.",
                    "Co trzeba sprawdzić przed dodaniem dwóch ułamków?",
                    "Sprawdź mianowniki. Jeżeli są różne, najpierw sprowadź ułamki do wspólnego mianownika."
            );
        }

        if (containsAny(text, "dziesięt", "decimal")) {
            prerequisites.add("Rozumienie wartości pozycyjnej cyfr i ułamków o mianowniku 10, 100 lub 1000.");
            return content(
                    prerequisites,
                    "Przecinek oddziela część całkowitą od części dziesiętnej. Pierwsze miejsce po przecinku oznacza części dziesiąte, drugie setne, a trzecie tysięczne. Podczas działań cyfry o tej samej wartości pozycyjnej muszą znaleźć się w jednej kolumnie.",
                    terms(
                            "część całkowita", "Fragment liczby znajdujący się przed przecinkiem.",
                            "część dziesiętna", "Cyfry po przecinku opisujące części mniejsze od jedności.",
                            "wartość pozycyjna", "Wartość cyfry zależna od miejsca, które zajmuje w liczbie."
                    ),
                    "Liczby dziesiętne pojawiają się w cenach, pomiarach długości, masy, temperatury i czasu.",
                    "Ustawienie przecinków w jednej kolumnie sprawia, że dodajemy lub odejmujemy jedności z jednościami, części dziesiąte z dziesiątymi i setne z setnymi.",
                    "Dlaczego podczas dodawania liczb dziesiętnych ustawiamy przecinki jeden pod drugim?",
                    "Aby cyfry o tej samej wartości pozycyjnej znalazły się w tych samych kolumnach."
            );
        }

        if (containsAny(text, "procent")) {
            prerequisites.add("Zamiana prostych ułamków na liczby dziesiętne.");
            return content(
                    prerequisites,
                    "Procent oznacza część ze stu: 1% = 1/100 = 0,01. Obliczając procent liczby, możemy zamienić procent na ułamek lub liczbę dziesiętną i wykonać mnożenie. Zawsze trzeba ustalić, która wartość jest całością, czyli odpowiada 100%.",
                    terms(
                            "procent", "Jedna setna całości, oznaczana symbolem %.",
                            "całość", "Wartość odpowiadająca 100%.",
                            "punkt procentowy", "Różnica pomiędzy dwiema wartościami podanymi w procentach."
                    ),
                    "Procenty opisują obniżki, podwyżki, wyniki testów, oprocentowanie, podatki oraz skład produktów.",
                    "Zamiana p% na p/100 pozwala traktować procent jak zwykły ułamek części całości. Mnożenie przez całość daje szukaną część.",
                    "Jak zapisać 25% w postaci ułamka i liczby dziesiętnej?",
                    "25% = 25/100 = 1/4 = 0,25."
            );
        }

        if (containsAny(text, "równan", "wyraż", "algebra", "proporcj")) {
            prerequisites.add("Kolejność wykonywania działań i działania odwrotne.");
            return content(
                    prerequisites,
                    "Litera w wyrażeniu oznacza liczbę, której wartość może być znana albo dopiero szukana. Równanie można porównać do wagi: obie strony muszą pozostać równe. Dlatego każdą operację wykonaną po jednej stronie wykonujemy również po drugiej.",
                    terms(
                            "niewiadoma", "Liczba oznaczona literą, której wartość chcemy znaleźć.",
                            "wyrażenie algebraiczne", "Zapis złożony z liczb, liter i znaków działań.",
                            "równanie", "Równość dwóch wyrażeń zawierająca niewiadomą."
                    ),
                    "Równania pozwalają obliczać brakujące ceny, długości, wiek, czas, prędkość i wiele innych nieznanych wartości.",
                    "Równość nie zmienia się, gdy po obu stronach wykonamy tę samą dozwoloną operację. To pozwala stopniowo pozostawić niewiadomą samą.",
                    "Dlaczego w równaniu wykonujemy tę samą operację po obu stronach?",
                    "Ponieważ tylko wtedy zachowujemy równość obu stron równania."
            );
        }

        if (containsAny(text, "potęg", "pierwiast")) {
            prerequisites.add("Mnożenie, dzielenie i rozkład liczb na czynniki.");
            return content(
                    prerequisites,
                    "Potęga jest krótkim zapisem wielokrotnego mnożenia tej samej liczby. Pierwiastek wykonuje działanie odwrotne — szuka liczby, która podniesiona do odpowiedniej potęgi daje liczbę podpierwiastkową. Wzory stosujemy dopiero po sprawdzeniu podstaw i wykładników.",
                    terms(
                            "podstawa potęgi", "Liczba, którą wielokrotnie mnożymy przez siebie.",
                            "wykładnik", "Liczba mówiąca, ile razy podstawa występuje jako czynnik.",
                            "pierwiastek", "Działanie odwrotne do potęgowania."
                    ),
                    "Potęgi opisują bardzo duże i bardzo małe liczby, pola i objętości, a pierwiastki pomagają obliczać długości.",
                    "Zapis aⁿ oznacza dokładnie n jednakowych czynników a. Reguły działań na potęgach wynikają z liczenia tych czynników.",
                    "Co oznacza zapis 3⁴?",
                    "3⁴ = 3 · 3 · 3 · 3 = 81."
            );
        }

        if (containsAny(text, "pole", "obwód", "area")) {
            prerequisites.add("Rozpoznawanie figur oraz mnożenie liczb.");
            return content(
                    prerequisites,
                    "Obwód opisuje długość brzegu figury, dlatego dodajemy długości boków. Pole mówi, ile jednostkowych kwadratów mieści się wewnątrz figury. Najpierw rozpoznaj figurę i dane, a dopiero potem wybierz odpowiedni wzór.",
                    terms(
                            "obwód", "Łączna długość wszystkich boków figury.",
                            "pole", "Miara powierzchni zajmowanej przez figurę.",
                            "wysokość", "Odcinek prostopadły do wybranej podstawy figury."
                    ),
                    "Pola i obwody wykorzystuje się przy planowaniu podłogi, ogrodzenia, malowania ścian i obliczaniu powierzchni działki.",
                    "Wzory na pola wynikają z liczenia lub przekształcania prostokątnych jednostek powierzchni. Jednostka pola jest kwadratowa, ponieważ mierzymy dwa wymiary.",
                    "Czym różni się pole od obwodu?",
                    "Obwód mierzy długość brzegu figury, a pole mierzy powierzchnię znajdującą się wewnątrz."
            );
        }

        if (containsAny(text, "brył", "graniastosłup", "ostrosłup", "sześcian", "prostopadłościan", "objęto")) {
            prerequisites.add("Pola figur płaskich i zamiana jednostek długości.");
            return content(
                    prerequisites,
                    "Bryła ma trzy wymiary: długość, szerokość i wysokość. Pole powierzchni otrzymujemy przez zsumowanie pól ścian, a objętość opisuje przestrzeń wewnątrz bryły. Siatka pomaga zobaczyć wszystkie ściany jako figury płaskie.",
                    terms(
                            "ściana", "Płaska figura tworząca powierzchnię bryły.",
                            "siatka bryły", "Rozłożona na płaszczyźnie powierzchnia wszystkich ścian.",
                            "objętość", "Miara przestrzeni zajmowanej przez bryłę."
                    ),
                    "Objętość wykorzystujemy przy obliczaniu pojemności pudełek, basenów, akwariów i pomieszczeń.",
                    "Objętość graniastosłupa jest iloczynem pola podstawy i wysokości, ponieważ bryłę można traktować jak warstwy jednakowych podstaw.",
                    "Jaką jednostkę ma objętość bryły mierzonej w centymetrach?",
                    "Centymetr sześcienny, czyli cm³."
            );
        }

        if (containsAny(text, "kąt", "trójką", "czworok", "okrąg", "koło", "figur", "symetri", "pitagor")) {
            prerequisites.add("Posługiwanie się linijką, ekierką i podstawowymi jednostkami długości.");
            return content(
                    prerequisites,
                    "W geometrii nie wystarczy ocenić rysunku wzrokiem. Rozwiązanie opieramy na definicjach, oznaczeniach i znanych własnościach figur. Najpierw wypisz dane, zaznacz je na rysunku, a potem wybierz zależność, która łączy je z szukaną wielkością.",
                    terms(
                            "własność figury", "Cecha prawdziwa dla każdej figury danego rodzaju.",
                            "dane", "Informacje podane w treści lub zaznaczone na rysunku.",
                            "wniosek", "Nowa informacja wynikająca z danych i znanych własności."
                    ),
                    "Geometria jest potrzebna w budownictwie, projektowaniu, mapach, grafice komputerowej i pomiarach.",
                    "Twierdzenia geometryczne opisują zależności prawdziwe niezależnie od wyglądu konkretnego rysunku. Dlatego zapis własności jest pewniejszy niż mierzenie obrazka.",
                    "Co należy zrobić przed rozpoczęciem obliczeń na rysunku geometrycznym?",
                    "Wypisz dane, zaznacz je na rysunku i nazwij własności figury, których można użyć."
            );
        }

        if (containsAny(text, "statyst", "wykres", "diagram", "prawdopodob", "dane")) {
            prerequisites.add("Porównywanie liczb i uważne odczytywanie skali.");
            return content(
                    prerequisites,
                    "Dane trzeba najpierw uporządkować i sprawdzić, co dokładnie opisują. Na wykresie zwracamy uwagę na tytuł, osie, skalę i jednostki. Prawdopodobieństwo porównuje liczbę wyników sprzyjających z liczbą wszystkich możliwych wyników.",
                    terms(
                            "dana", "Pojedyncza informacja zebrana podczas obserwacji lub pomiaru.",
                            "skala", "Informacja, jaką wartość oznacza odstęp na osi wykresu.",
                            "prawdopodobieństwo", "Liczbowa ocena szansy wystąpienia zdarzenia."
                    ),
                    "Analiza danych pomaga rozumieć wyniki ankiet, pogodę, sport, badania i informacje przedstawiane w mediach.",
                    "Porządkowanie danych ujawnia zależności, których nie widać w nieuporządkowanej liście. Prawdopodobieństwo wynika z porównania korzystnych możliwości ze wszystkimi możliwościami.",
                    "Jakie cztery elementy wykresu trzeba przeczytać przed wyciągnięciem wniosku?",
                    "Tytuł, opisy osi, skalę oraz jednostkę."
            );
        }

        if (containsAny(text, "prędko", "droga", "czas", "jednost", "miar", "pienią", "temperatur", "kalendar")) {
            prerequisites.add("Mnożenie, dzielenie i zamiana prostych jednostek.");
            return content(
                    prerequisites,
                    "W zadaniach praktycznych liczba bez jednostki często nie ma pełnego znaczenia. Przed działaniem zapisz dane wraz z jednostkami i sprawdź, czy są zgodne. Jeżeli nie, wykonaj zamianę, a dopiero potem podstawiaj wartości do działania lub wzoru.",
                    terms(
                            "wielkość", "Cecha, którą można zmierzyć, np. długość, czas lub masa.",
                            "jednostka", "Umówiona miara używana do zapisu wyniku pomiaru.",
                            "zamiana jednostek", "Zapisanie tej samej wielkości za pomocą innej jednostki."
                    ),
                    "Jednostki i obliczenia praktyczne są potrzebne podczas zakupów, gotowania, podróży, pomiarów i planowania czasu.",
                    "Zamiana jednostki nie zmienia mierzonej wielkości — zmienia tylko liczbę używaną do jej zapisu. Dlatego wszystkie dane muszą być zgodne przed obliczeniem.",
                    "Co robisz, gdy w jednym zadaniu droga jest w kilometrach, a druga w metrach?",
                    "Przed działaniem zamieniam je na tę samą jednostkę."
            );
        }

        if (containsAny(text, "dzielnik", "wielokrot", "pierwsz", "złożon", "nwd", "nww", "podzielno")) {
            prerequisites.add("Tabliczka mnożenia oraz dzielenie bez reszty.");
            return content(
                    prerequisites,
                    "Własności liczb naturalnych wynikają z ich rozkładu na czynniki. Dzielnik mieści się w liczbie całkowitą liczbę razy, a wielokrotność powstaje przez pomnożenie liczby przez liczbę naturalną. Rozkład na czynniki pierwsze porządkuje te zależności.",
                    terms(
                            "dzielnik", "Liczba, przez którą można podzielić bez reszty.",
                            "wielokrotność", "Wynik mnożenia danej liczby przez liczbę naturalną.",
                            "liczba pierwsza", "Liczba większa od 1 mająca dokładnie dwa dzielniki: 1 i samą siebie."
                    ),
                    "Podzielność pomaga dzielić przedmioty na równe grupy, planować cykliczne wydarzenia i upraszczać ułamki.",
                    "Rozkład na czynniki pierwsze pokazuje podstawowe „cegiełki” liczby. Porównanie tych czynników pozwala znaleźć NWD i NWW.",
                    "Po czym poznasz, że liczba jest pierwsza?",
                    "Ma dokładnie dwa dodatnie dzielniki: 1 i samą siebie."
            );
        }

        if (containsAny(text, "dodaw", "odejm", "mnoż", "dziel", "rachunk", "liczb")) {
            prerequisites.add("Rozpoznawanie znaków działań i wartości pozycyjnej cyfr.");
            return content(
                    prerequisites,
                    "Działanie matematyczne opisuje konkretną zmianę: dodawanie łączy, odejmowanie znajduje różnicę, mnożenie zastępuje wielokrotne dodawanie, a dzielenie tworzy równe grupy. Przed liczeniem nazwij działanie i oszacuj, jakiego wyniku się spodziewasz.",
                    terms(
                            "składnik", "Jedna z liczb dodawanych do siebie.",
                            "wynik działania", "Liczba otrzymana po poprawnym wykonaniu działania.",
                            "działanie odwrotne", "Działanie pozwalające sprawdzić wynik, np. odejmowanie dla dodawania."
                    ),
                    "Podstawowe działania wykorzystujemy podczas zakupów, dzielenia przedmiotów, planowania czasu i porównywania ilości.",
                    "Algorytmy rachunkowe porządkują cyfry według ich wartości pozycyjnej. Działanie odwrotne pozwala sprawdzić, czy wynik prowadzi z powrotem do danych.",
                    "Jak możesz sprawdzić wynik działania?",
                    "Wykonaj działanie odwrotne i zobacz, czy otrzymasz jedną z danych początkowych."
            );
        }

        String firstStep = lesson.getSteps().isEmpty()
                ? "Najpierw odczytaj dane i nazwij szukaną wielkość."
                : lesson.getSteps().getFirst();
        prerequisites.add("Uważne czytanie poleceń i zapisywanie danych.");
        return content(
                prerequisites,
                lesson.getIntroduction() + " Temat „" + lesson.getTitle() + "” najlepiej opanować przez rozpoznanie danych, nazwanie właściwej reguły i świadome wykonanie kolejnych kroków. Nie zaczynaj od przypadkowego działania — najpierw ustal, co oznaczają podane informacje.",
                terms(
                        "dane", "Informacje podane w treści zadania.",
                        "szukana", "Wielkość lub liczba, którą trzeba obliczyć.",
                        "sprawdzenie", "Kontrola, czy wynik spełnia warunki zadania i ma sens."
                ),
                "Umiejętność „" + lesson.getTitle() + "” pomaga porządkować informacje, planować rozwiązanie i podejmować poprawne decyzje w zadaniach szkolnych oraz codziennych sytuacjach.",
                "Stała kolejność kroków zmniejsza ryzyko pominięcia danych i pozwala łatwo znaleźć miejsce ewentualnego błędu.",
                "Od jakiej czynności należy zacząć zadanie z tego tematu?",
                firstStep
        );
    }

    private List<String> gradePrerequisites(int grade) {
        if (grade <= 2) return new ArrayList<>(List.of("Liczenie i porównywanie liczb w poznanym zakresie."));
        if (grade <= 4) return new ArrayList<>(List.of("Sprawne wykonywanie podstawowych działań na liczbach naturalnych."));
        if (grade <= 6) return new ArrayList<>(List.of("Kolejność wykonywania działań oraz kontrola wyniku."));
        return new ArrayList<>(List.of("Swobodne wykonywanie działań i zapisywanie kolejnych etapów rozwiązania."));
    }

    private boolean containsAny(String text, String... fragments) {
        for (String fragment : fragments) if (text.contains(fragment)) return true;
        return false;
    }

    private List<LessonKeyTerm> terms(String... values) {
        List<LessonKeyTerm> terms = new ArrayList<>();
        for (int index = 0; index < values.length; index += 2) {
            terms.add(new LessonKeyTerm(values[index], values[index + 1]));
        }
        return terms;
    }

    private GeneratedEnrichment content(
            List<String> prerequisites,
            String conceptExplanation,
            List<LessonKeyTerm> keyTerms,
            String realLifeContext,
            String whyItWorks,
            String quickCheckQuestion,
            String quickCheckAnswer
    ) {
        return new GeneratedEnrichment(
                List.copyOf(prerequisites), conceptExplanation, List.copyOf(keyTerms),
                realLifeContext, whyItWorks, quickCheckQuestion, quickCheckAnswer
        );
    }

    record GeneratedEnrichment(
            List<String> prerequisites,
            String conceptExplanation,
            List<LessonKeyTerm> keyTerms,
            String realLifeContext,
            String whyItWorks,
            String quickCheckQuestion,
            String quickCheckAnswer
    ) {
    }
}
