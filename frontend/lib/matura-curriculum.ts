import { expandedMaturaLessons } from "./matura-expanded-curriculum.ts";
import { extraMaturaPractices } from "./matura-practice-banks.ts";

export type MaturaLevel = "podstawa" | "rozszerzenie";

export type MaturaPractice = { question: string; options: string[]; answer: string; explanation: string };
export type PracticeTuple = [string, string[], string, string];

export type MaturaLesson = {
  slug: string;
  grade: 1 | 2 | 3 | 4;
  level: MaturaLevel;
  title: string;
  intro: string;
  rule: string;
  example: { task: string; steps: string[]; answer: string };
  practices: MaturaPractice[];
};

function lesson(
  grade: MaturaLesson["grade"], level: MaturaLevel, slug: string, title: string, intro: string, rule: string,
  example: [string, string, string, string], practice: PracticeTuple,
): MaturaLesson {
  const practiceTuples = [practice, ...(extraMaturaPractices[slug] ?? [])];
  return {
    grade, level, slug, title, intro, rule,
    example: { task: example[0], steps: [example[1], example[2]], answer: example[3] },
    practices: practiceTuples.map(([question, options, answer, explanation]) => ({ question, options, answer, explanation })),
  };
}

const coreMaturaLessons: MaturaLesson[] = [
  lesson(1, "podstawa", "przedzialy-liczbowe", "Przedziały liczbowe",
    "Zapisuj nierówności jako przedziały i szukaj ich części wspólnej.",
    "Część wspólna zawiera tylko liczby należące do obu przedziałów. Nawias kwadratowy oznacza, że koniec należy do zbioru.",
    ["Wyznacz (−2, 5] ∩ [1, 7).", "Lewy koniec wspólnej części to 1 i należy do obu zbiorów.", "Prawy koniec to 5 i także należy do obu zbiorów.", "[1, 5]"],
    ["Jaki przedział opisuje x > 1 oraz x ≤ 3?", ["[1, 3]", "(1, 3]", "(1, 3)"], "(1, 3]", "Jedynka nie należy do rozwiązania, trójka należy."]),
  lesson(1, "podstawa", "potegi-i-pierwiastki", "Potęgi i pierwiastki",
    "Upraszczaj działania, korzystając z praw potęgowania.",
    "Przy mnożeniu potęg o tej samej podstawie dodajemy wykładniki: a^m · a^n = a^(m+n).",
    ["Oblicz 2³ · 2⁴.", "Podstawa jest taka sama, więc 3 + 4 = 7.", "2⁷ to 128.", "128"],
    ["Ile wynosi (3²)³?", ["243", "729", "81"], "729", "(3²)³ = 3⁶ = 729."]),
  lesson(1, "podstawa", "logarytm-jako-wykladnik", "Logarytm jako wykładnik",
    "Zrozum logarytm jako pytanie o potęgę.",
    "log_a b = c oznacza dokładnie to samo co a^c = b (dla a > 0 i a ≠ 1).",
    ["Oblicz log₂ 8.", "Szukamy wykładnika, dla którego 2 do tej potęgi daje 8.", "Ponieważ 2³ = 8, wykładnik wynosi 3.", "3"],
    ["Ile wynosi log₃ 81?", ["3", "4", "9"], "4", "3⁴ = 81, więc log₃ 81 = 4."]),
  lesson(1, "podstawa", "funkcja-liniowa", "Funkcja liniowa",
    "Odczytuj współczynniki, obliczaj wartości i miejsca zerowe.",
    "Dla f(x) = ax + b wartość obliczamy przez podstawienie x. Miejsce zerowe spełnia ax + b = 0.",
    ["Dla f(x) = 2x − 3 oblicz f(4).", "Podstaw x = 4: f(4) = 2 · 4 − 3.", "8 − 3 = 5.", "5"],
    ["Jakie jest miejsce zerowe f(x) = 3x − 6?", ["−2", "2", "6"], "2", "Z równania 3x − 6 = 0 otrzymujemy x = 2."]),
  lesson(1, "podstawa", "funkcja-kwadratowa", "Funkcja kwadratowa",
    "Znajdź miejsca zerowe i powiąż je z wykresem paraboli.",
    "Miejsca zerowe to wartości x, dla których f(x) = 0. Rozkład na czynniki często pozwala je odczytać od razu.",
    ["Rozwiąż x² − 5x + 6 = 0.", "Rozłóż trójmian: x² − 5x + 6 = (x − 2)(x − 3).", "Iloczyn jest zerem, gdy x = 2 lub x = 3.", "x = 2 lub x = 3"],
    ["Jakie są miejsca zerowe x² − 4x + 3?", ["1 i 3", "−1 i −3", "2 i 3"], "1 i 3", "x² − 4x + 3 = (x − 1)(x − 3)."]),
  lesson(1, "rozszerzenie", "wartosc-bezwzgledna", "Równania z wartością bezwzględną",
    "Rozpatruj dwa możliwe znaki wyrażenia pod kreskami.",
    "|A| = b dla b > 0 oznacza A = b lub A = −b. Oba otrzymane wyniki trzeba sprawdzić.",
    ["Rozwiąż |2x − 1| = 5.", "Pierwszy przypadek: 2x − 1 = 5, więc x = 3.", "Drugi: 2x − 1 = −5, więc x = −2.", "x = −2 lub x = 3"],
    ["Rozwiąż |x − 2| = 4.", ["x = −2 lub x = 6", "x = 2 lub x = 6", "x = −4 lub x = 4"], "x = −2 lub x = 6", "x − 2 = 4 lub x − 2 = −4."]),
  lesson(1, "rozszerzenie", "zmiana-podstawy-logarytmu", "Zmiana podstawy logarytmu",
    "Porównuj potęgi i upraszczaj logarytmy o różnych podstawach.",
    "Jeśli obie liczby są potęgami tej samej podstawy, zamień logarytm na iloraz wykładników.",
    ["Oblicz log₄ 8.", "Zapisz 4 = 2² oraz 8 = 2³.", "(2²)^(3/2) = 2³, więc log₄ 8 = 3/2.", "3/2"],
    ["Ile wynosi log₉ 27?", ["2/3", "3/2", "3"], "3/2", "9 = 3², a 27 = 3³; szukany wykładnik to 3/2."]),
  lesson(1, "rozszerzenie", "parametr-w-trojmianie", "Parametr w trójmianie",
    "Ustal parametr z warunku dotyczącego miejsca zerowego.",
    "Gdy podana liczba jest miejscem zerowym, można podstawić ją za x i rozwiązać równanie względem parametru.",
    ["Dla jakiego m liczba 3 jest miejscem zerowym x² − (m + 1)x + m?", "Podstaw x = 3: 9 − 3(m + 1) + m = 0.", "Po uproszczeniu 6 − 2m = 0, więc m = 3.", "m = 3"],
    ["Dla jakiego m liczba 5 jest miejscem zerowym x² − (m + 1)x + m?", ["m = 4", "m = 5", "m = 6"], "m = 5", "Po podstawieniu x = 5 otrzymujemy 20 − 4m = 0."]),

  lesson(2, "podstawa", "wzory-skroconego-mnozenia", "Wzory skróconego mnożenia",
    "Rozwijaj i rozpoznawaj kwadrat sumy oraz różnicy.",
    "(a + b)² = a² + 2ab + b², natomiast (a − b)² = a² − 2ab + b².",
    ["Rozwiń (x + 3)².", "We wzorze a = x, b = 3.", "x² + 2 · x · 3 + 3² = x² + 6x + 9.", "x² + 6x + 9"],
    ["Który zapis jest równy (x − 4)²?", ["x² − 16", "x² − 8x + 16", "x² + 8x + 16"], "x² − 8x + 16", "Środkowy wyraz to −2 · x · 4."]),
  lesson(2, "podstawa", "rownania-kwadratowe", "Równania kwadratowe",
    "Rozwiązuj proste równania przez rozkład na czynniki.",
    "Jeżeli iloczyn dwóch wyrażeń jest zerem, co najmniej jeden z czynników musi być zerem.",
    ["Rozwiąż x² − 9 = 0.", "Użyj różnicy kwadratów: (x − 3)(x + 3) = 0.", "Stąd x = 3 lub x = −3.", "x = −3 lub x = 3"],
    ["Rozwiąż x² − 16 = 0.", ["x = −4 lub x = 4", "x = 4", "x = −8 lub x = 8"], "x = −4 lub x = 4", "x² − 16 = (x − 4)(x + 4)."]),
  lesson(2, "podstawa", "uklady-rownan", "Układy równań",
    "Dodawaj równania stronami, aby wyeliminować niewiadomą.",
    "Gdy współczynniki przy jednej niewiadomej są przeciwne, dodanie równań usuwa tę niewiadomą.",
    ["Rozwiąż x + y = 8 oraz x − y = 2.", "Dodaj równania: 2x = 10, więc x = 5.", "Podstaw do x + y = 8: y = 3.", "x = 5, y = 3"],
    ["Suma dwóch liczb wynosi 10, a ich różnica 4. Która para spełnia oba warunki?", ["x = 6, y = 4", "x = 7, y = 3", "x = 3, y = 7"], "x = 7, y = 3", "Układ x + y = 10 oraz x − y = 4 daje po dodaniu równań 2x = 14, zatem x = 7 i y = 3."]),
  lesson(2, "podstawa", "ciag-arytmetyczny", "Ciąg arytmetyczny",
    "Wyznaczaj kolejne wyrazy z pierwszego wyrazu i różnicy.",
    "W ciągu arytmetycznym aₙ = a₁ + (n − 1)r.",
    ["Dane są a₁ = 3 i r = 4. Oblicz a₅.", "Od pierwszego do piątego wyrazu wykonujemy cztery kroki.", "a₅ = 3 + 4 · 4 = 19.", "19"],
    ["Jeśli a₁ = 2 i r = 3, to ile wynosi a₆?", ["15", "17", "20"], "17", "a₆ = 2 + 5 · 3 = 17."]),
  lesson(2, "podstawa", "trygonometria-trojkata", "Trygonometria trójkąta",
    "Obliczaj sinus kąta ostrego w trójkącie prostokątnym.",
    "Sinus kąta ostrego to długość przyprostokątnej leżącej naprzeciw tego kąta podzielona przez przeciwprostokątną.",
    ["Bok naprzeciw kąta ma 3, a przeciwprostokątna 5. Oblicz sinus.", "Zapisz stosunek odpowiednich boków: 3/5.", "Ułamek jest już nieskracalny.", "3/5"],
    ["Bok naprzeciw kąta ma 5, a przeciwprostokątna 13. Ile wynosi sinus?", ["5/13", "13/5", "12/13"], "5/13", "Sinus to przeciwległa przyprostokątna podzielona przez przeciwprostokątną."]),
  lesson(2, "rozszerzenie", "twierdzenie-o-reszcie", "Twierdzenie o reszcie",
    "Sprawdzaj podzielność wielomianu przez x − a.",
    "Reszta z dzielenia wielomianu P(x) przez x − a jest równa P(a). Gdy P(a) = 0, x − a jest czynnikiem.",
    ["Czy P(x) = x³ − 4x² + x + 6 dzieli się przez x − 2?", "Oblicz P(2) = 8 − 16 + 2 + 6.", "P(2) = 0, więc dzieli się bez reszty.", "Tak"],
    ["Czy P(x) = x³ − 3x² − 4x + 12 dzieli się przez x − 3?", ["Tak", "Nie", "Tylko dla x = 0"], "Tak", "P(3) = 27 − 27 − 12 + 12 = 0."]),
  lesson(2, "rozszerzenie", "wzory-viete", "Wzory Viète’a",
    "Odczytuj sumę i iloczyn pierwiastków równania kwadratowego.",
    "Dla x² + px + q = 0 suma pierwiastków to −p, a iloczyn to q.",
    ["Jakie pierwiastki ma x² − 5x + 6 = 0?", "Szukamy liczb o sumie 5 i iloczynie 6.", "Spełniają to 2 i 3.", "2 i 3"],
    ["Pierwiastki mają sumę 7 i iloczyn 10. Która para pasuje?", ["1 i 10", "2 i 5", "3 i 4"], "2 i 5", "2 + 5 = 7 i 2 · 5 = 10."]),
  lesson(2, "rozszerzenie", "nierownosci-wielomianowe", "Nierówności wielomianowe",
    "Wyznaczaj znaki iloczynu na przedziałach osi liczbowej.",
    "Iloczyn dwóch czynników liniowych jest dodatni poza ich miejscami zerowymi, a ujemny między nimi.",
    ["Rozwiąż (x − 1)(x − 4) > 0.", "Miejsca zerowe to 1 i 4.", "Poza przedziałem między nimi oba czynniki mają ten sam znak.", "x < 1 lub x > 4"],
    ["Rozwiąż (x − 2)(x − 5) < 0.", ["x < 2 lub x > 5", "2 < x < 5", "2 ≤ x ≤ 5"], "2 < x < 5", "Iloczyn jest ujemny między miejscami zerowymi."]),

  lesson(3, "podstawa", "ciag-geometryczny", "Ciąg geometryczny",
    "Mnoż kolejne wyrazy przez stały iloraz.",
    "W ciągu geometrycznym aₙ = a₁ · q^(n−1).",
    ["Dane są a₁ = 2 i q = 3. Oblicz a₄.", "Do czwartego wyrazu wykonujemy trzy mnożenia przez 3.", "a₄ = 2 · 3³ = 54.", "54"],
    ["Jeśli a₁ = 5 i q = 2, ile wynosi a₄?", ["20", "40", "80"], "40", "a₄ = 5 · 2³ = 40."]),
  lesson(3, "podstawa", "procent-skladany", "Procent składany",
    "Obliczaj wzrost procentowy w kolejnych okresach.",
    "Po każdym okresie podstawa obliczania procentu zmienia się. Wzrost o p% przez n okresów daje kwotę K · (1 + p/100)^n.",
    ["Kwota 1000 zł rośnie o 10% przez dwa lata. Ile wynosi?", "Po pierwszym roku: 1000 · 1,1 = 1100 zł.", "Po drugim: 1100 · 1,1 = 1210 zł.", "1210 zł"],
    ["Kwota 200 zł rośnie o 5% przez dwa okresy. Ile wynosi?", ["210 zł", "220,50 zł", "225 zł"], "220,50 zł", "200 · 1,05² = 220,50 zł."]),
  lesson(3, "podstawa", "pole-trojkata", "Pole trójkąta",
    "Dobieraj wzór do danych o bokach i kącie.",
    "Gdy znamy dwa boki i kąt między nimi, P = 1/2 · a · b · sin γ.",
    ["Boki mają 6 cm i 8 cm, a kąt między nimi 90°. Oblicz pole.", "sin 90° = 1.", "P = 1/2 · 6 · 8 · 1 = 24 cm².", "24 cm²"],
    ["Przyprostokątne mają 5 cm i 12 cm. Jakie jest pole?", ["17 cm²", "30 cm²", "60 cm²"], "30 cm²", "P = 1/2 · 5 · 12 = 30 cm²."]),
  lesson(3, "podstawa", "odleglosc-punktow", "Odległość punktów",
    "Stosuj twierdzenie Pitagorasa w układzie współrzędnych.",
    "Dla A(x₁,y₁) i B(x₂,y₂) odległość wynosi √((x₂−x₁)² + (y₂−y₁)²).",
    ["Oblicz odległość między (0,0) i (3,4).", "Różnice współrzędnych to 3 i 4.", "√(3² + 4²) = √25 = 5.", "5"],
    ["Jaka jest odległość między (1,1) i (4,5)?", ["4", "5", "7"], "5", "Różnice to 3 i 4, więc odległość wynosi 5."]),
  lesson(3, "podstawa", "objetosc-walca", "Objętość walca",
    "Łącz pole koła z wysokością bryły.",
    "Objętość walca to V = πr²h, gdzie r to promień podstawy, a h to wysokość.",
    ["Walec ma r = 2 cm i h = 5 cm. Oblicz V.", "Pole podstawy wynosi π · 2² = 4π cm².", "V = 4π · 5 = 20π cm³.", "20π cm³"],
    ["Walec ma r = 3 cm i h = 4 cm. Jaka jest objętość?", ["12π cm³", "36π cm³", "48π cm³"], "36π cm³", "V = π · 3² · 4 = 36π cm³."]),
  lesson(3, "rozszerzenie", "tozsamosci-trygonometryczne", "Tożsamości trygonometryczne",
    "Wyznaczaj drugą funkcję trygonometryczną z jedynki trygonometrycznej.",
    "Dla każdego kąta sin² α + cos² α = 1. Dla kąta ostrego oba wyniki są dodatnie.",
    ["Jeśli sin α = 3/5 i α jest ostry, oblicz cos α.", "cos² α = 1 − 9/25 = 16/25.", "Dla kąta ostrego cos α = 4/5.", "4/5"],
    ["Jeśli sin α = 5/13 i α jest ostry, ile wynosi cos α?", ["8/13", "12/13", "13/12"], "12/13", "cos² α = 1 − 25/169 = 144/169."]),
  lesson(3, "rozszerzenie", "rownanie-okregu", "Równanie okręgu",
    "Odczytuj środek i promień z równania kanonicznego.",
    "Okrąg (x − a)² + (y − b)² = r² ma środek (a,b) i promień r.",
    ["Odczytaj środek i promień: (x − 2)² + (y + 1)² = 9.", "x − 2 i y + 1 oznaczają środek (2,−1).", "r² = 9, więc r = 3.", "S = (2,−1), r = 3"],
    ["Jaki jest środek i promień (x + 3)² + (y − 2)² = 16?", ["S = (3,−2), r = 4", "S = (−3,2), r = 4", "S = (−3,2), r = 16"], "S = (−3,2), r = 4", "Zwróć uwagę na znaki w nawiasach i pierwiastek z 16."]),
  lesson(3, "rozszerzenie", "twierdzenie-sinusow", "Twierdzenie sinusów",
    "Porównuj bok z sinusem kąta leżącego naprzeciw.",
    "W każdym trójkącie a/sin A = b/sin B. Boki i kąty muszą tworzyć odpowiadające sobie pary.",
    ["a = 6, sin A = 1/2, sin B = 1. Oblicz b.", "Zapisz 6/(1/2) = b/1.", "Lewa strona to 12, więc b = 12.", "12"],
    ["a = 5, sin A = 1/2, sin B = 3/5. Oblicz b.", ["3", "6", "10"], "6", "b = 5 · (3/5) / (1/2) = 6."]),

  lesson(4, "podstawa", "regula-mnozenia", "Reguła mnożenia",
    "Zliczaj wszystkie możliwe pary wyborów.",
    "Jeśli pierwszy wybór ma m możliwości, a niezależny drugi n, razem mamy m · n wyników.",
    ["Są 3 bluzki i 4 pary spodni. Ile strojów można ułożyć?", "Do każdej z 3 bluzek pasują 4 pary spodni.", "3 · 4 = 12 strojów.", "12"],
    ["Wybierasz jedną z 4 zup i jedno z 3 dań. Ile zestawów powstanie?", ["7", "12", "24"], "12", "4 · 3 = 12."]),
  lesson(4, "podstawa", "prawdopodobienstwo-klasyczne", "Prawdopodobieństwo klasyczne",
    "Porównuj liczbę korzystnych i wszystkich jednakowo możliwych wyników.",
    "P(A) = liczba wyników sprzyjających A / liczba wszystkich wyników, gdy wyniki są jednakowo prawdopodobne.",
    ["Rzucasz kostką. Jakie jest P(liczby parzystej)?", "Wyniki parzyste to 2, 4 i 6: trzy możliwości.", "Wszystkich wyników jest 6, więc P = 3/6 = 1/2.", "1/2"],
    ["Jakie jest P(wyniku większego niż 4) na kostce?", ["1/6", "1/3", "1/2"], "1/3", "Sprzyjają wyniki 5 i 6, więc 2/6 = 1/3."]),
  lesson(4, "podstawa", "srednia-i-mediana", "Średnia i mediana",
    "Odróżniaj średnią arytmetyczną od środkowej wartości.",
    "Średnia to suma wyników podzielona przez ich liczbę. Mediana to środkowa wartość po uporządkowaniu danych.",
    ["Oblicz średnią liczb 4, 4, 5, 7.", "Suma wynosi 20, a liczb jest 4.", "20 : 4 = 5.", "5"],
    ["Jaka jest średnia liczb 2, 3, 3, 4?", ["2,5", "3", "3,5"], "3", "Suma 12 podzielona przez 4 daje 3."]),
  lesson(4, "podstawa", "optymalizacja-paraboli", "Optymalizacja z parabolą",
    "Szukaj największej wartości funkcji kwadratowej.",
    "Parabola o ujemnym współczynniku przy x² ma maksimum w wierzchołku. Dla ax²+bx+c współrzędna wierzchołka to x = −b/(2a).",
    ["Znajdź maksimum f(x) = −x² + 6x.", "a = −1 i b = 6, więc x = −6/(−2) = 3.", "f(3) = −9 + 18 = 9.", "9 dla x = 3"],
    ["Dla jakiego x funkcja −x² + 8x ma maksimum?", ["2", "4", "8"], "4", "Wierzchołek ma x = −8/(2 · −1) = 4."]),
  lesson(4, "podstawa", "procenty-na-maturze", "Procenty w zadaniach maturalnych",
    "Rozpoznawaj, od jakiej kwoty obliczyć zmianę procentową.",
    "Po obniżce o p% pozostaje (100 − p)% ceny początkowej.",
    ["Cena 200 zł spadła o 15%. Jaka jest nowa cena?", "15% z 200 zł to 30 zł.", "200 − 30 = 170 zł.", "170 zł"],
    ["Cena 120 zł spadła o 25%. Ile teraz wynosi?", ["90 zł", "95 zł", "100 zł"], "90 zł", "25% z 120 zł to 30 zł, więc nowa cena to 90 zł."]),
  lesson(4, "rozszerzenie", "kombinacje", "Kombinacje",
    "Zliczaj wybory bez uwzględniania kolejności.",
    "Liczba sposobów wyboru k elementów z n to C(n,k) = n!/(k!(n−k)!).",
    ["Na ile sposobów wybierzesz 2 osoby z 5?", "Z uporządkowaniem jest 5 · 4 = 20 par.", "Każdą parę policzono dwa razy, więc 20 : 2 = 10.", "10"],
    ["Z sześcioosobowej grupy wybieramy dwuosobową delegację. Ile różnych delegacji można utworzyć?", ["12", "15", "30"], "15", "Kolejność osób w delegacji nie ma znaczenia, dlatego 6 · 5 : 2 = 15."]),
  lesson(4, "rozszerzenie", "prawdopodobienstwo-warunkowe", "Prawdopodobieństwo warunkowe",
    "Ogranicz przestrzeń wyników do zdarzenia, o którym już wiesz.",
    "P(A|B) obliczamy wśród wyników spełniających B, a nie wśród wszystkich pierwotnych wyników.",
    ["Rzut kostką: wiadomo, że wynik jest parzysty. Jakie jest P(wynik > 3)?", "Pozostały wyniki 2, 4 i 6.", "Sprzyjają 4 i 6, czyli 2 z 3 wyników.", "2/3"],
    ["Wiadomo, że wynik kostki jest > 2. Jakie jest P(wyniku parzystego)?", ["1/3", "1/2", "2/3"], "1/2", "Możliwe są 3, 4, 5, 6; parzyste 4 i 6, więc 2/4 = 1/2."]),
  lesson(4, "rozszerzenie", "pochodna-funkcji", "Pochodna funkcji",
    "Wyznaczaj nachylenie stycznej i badaj zmianę funkcji.",
    "Pochodna x^n to n·x^(n−1). Pochodną sumy liczymy składnik po składniku.",
    ["Dla f(x) = x³ − 2x oblicz f′(2).", "f′(x) = 3x² − 2.", "f′(2) = 3 · 4 − 2 = 10.", "10"],
    ["Dla f(x) = x² + 3x ile wynosi f′(2)?", ["5", "7", "10"], "7", "f′(x) = 2x + 3, więc f′(2) = 7."]),
];

export const maturaLessons: MaturaLesson[] = [...coreMaturaLessons, ...expandedMaturaLessons];

export const maturaGrades = [1, 2, 3, 4] as const;

export function lessonsForGrade(grade: number, level?: MaturaLevel) {
  return maturaLessons.filter((item) => item.grade === grade && (!level || item.level === level));
}

export function lessonBySlug(slug: string) {
  return maturaLessons.find((item) => item.slug === slug);
}
