import type { PracticeTuple } from "./matura-curriculum.ts";

export const extraMaturaPractices: Record<string, PracticeTuple[]> = {
  "przedzialy-liczbowe": [
    ["Wyznacz [−3, 2) ∩ (0, 5].", ["(0, 2)", "[−3, 5]", "[0, 2]"], "(0, 2)", "Wspólne są liczby większe od 0 i mniejsze od 2; żaden koniec nie należy do obu przedziałów."],
    ["Który zapis opisuje x < −1?", ["(−∞, −1)", "(−1, ∞)", "(−∞, −1]"], "(−∞, −1)", "Nierówność jest ostra, więc przy −1 używamy nawiasu okrągłego."],
  ],
  "potegi-i-pierwiastki": [
    ["Uprość 5⁷ : 5³.", ["5⁴", "5¹⁰", "5³"], "5⁴", "Przy dzieleniu potęg o tej samej podstawie odejmujemy wykładniki: 7 − 3 = 4."],
    ["Ile wynosi √144 + √25?", ["13", "17", "169"], "17", "√144 = 12 i √25 = 5, więc suma wynosi 17."],
  ],
  "logarytm-jako-wykladnik": [
    ["Ile wynosi log₅ 125?", ["2", "3", "5"], "3", "5³ = 125."],
    ["Który zapis jest równoważny log₂ 16 = 4?", ["2⁴ = 16", "4² = 16", "16² = 4"], "2⁴ = 16", "Podstawa logarytmu staje się podstawą potęgi, a wynik logarytmu jej wykładnikiem."],
  ],
  "funkcja-liniowa": [
    ["Dla f(x) = −2x + 7 oblicz f(3).", ["1", "5", "13"], "1", "f(3) = −2 · 3 + 7 = 1."],
    ["Jaki współczynnik kierunkowy ma y = 4x − 9?", ["−9", "4", "9"], "4", "W zapisie y = ax + b współczynnik kierunkowy to a."],
  ],
  "funkcja-kwadratowa": [
    ["Jaki jest wierzchołek paraboli y = (x − 2)² + 1?", ["(2, 1)", "(−2, 1)", "(1, 2)"], "(2, 1)", "Z postaci y = (x − p)² + q odczytujemy wierzchołek (p,q)."],
    ["Ile miejsc zerowych ma y = x² + 4?", ["0", "1", "2"], "0", "x² nie może być równe −4 dla liczby rzeczywistej."],
  ],
  "wartosc-bezwzgledna": [
    ["Rozwiąż |2x| = 8.", ["x = 4", "x = −4 lub x = 4", "x = −8 lub x = 8"], "x = −4 lub x = 4", "Z |2x| = 8 mamy 2x = 8 lub 2x = −8."],
    ["Ile rozwiązań ma równanie |x + 1| = −2?", ["0", "1", "2"], "0", "Wartość bezwzględna nigdy nie jest ujemna."],
  ],
  "zmiana-podstawy-logarytmu": [
    ["Ile wynosi log₈ 4?", ["1/2", "2/3", "3/2"], "2/3", "8 = 2³, a 4 = 2², więc szukany wykładnik to 2/3."],
    ["Uzupełnij: log₂ 7 = ...", ["ln 7 / ln 2", "ln 2 / ln 7", "ln 14"], "ln 7 / ln 2", "Korzystamy ze wzoru log_a b = ln b / ln a."],
  ],
  "parametr-w-trojmianie": [
    ["Dla jakiego m liczba 2 jest zerem x² + mx − 6?", ["m = −1", "m = 1", "m = 2"], "m = 1", "Po podstawieniu: 4 + 2m − 6 = 0, stąd m = 1."],
    ["Jeśli x² − 4x + m ma pierwiastek 2, to m wynosi:", ["0", "4", "8"], "4", "Podstawienie x = 2 daje 4 − 8 + m = 0."],
  ],
  "wzory-skroconego-mnozenia": [
    ["Rozwiń (2x + 1)².", ["4x² + 1", "4x² + 4x + 1", "2x² + 4x + 1"], "4x² + 4x + 1", "Kwadrat sumy daje (2x)² + 2 · 2x · 1 + 1²."],
    ["Rozłóż x² − 25 na czynniki.", ["(x − 5)(x + 5)", "(x − 5)²", "(x − 25)(x + 1)"], "(x − 5)(x + 5)", "To różnica kwadratów x² − 5²."],
  ],
  "rownania-kwadratowe": [
    ["Rozwiąż x² − 7x + 12 = 0.", ["x = 3 lub x = 4", "x = −3 lub x = −4", "x = 2 lub x = 6"], "x = 3 lub x = 4", "Trójmian rozkłada się na (x − 3)(x − 4)."],
    ["Ile rozwiązań ma x² + 2x + 1 = 0?", ["0", "1", "2"], "1", "To (x + 1)² = 0, więc mamy jeden podwójny pierwiastek."],
  ],
  "uklady-rownan": [
    ["Rozwiąż x + y = 7 oraz x − y = 1.", ["x = 4, y = 3", "x = 3, y = 4", "x = 6, y = 1"], "x = 4, y = 3", "Po dodaniu równań 2x = 8, a następnie y = 3."],
    ["Która para spełnia 2x + y = 9 i x − y = 0?", ["(3, 3)", "(4, 1)", "(2, 5)"], "(3, 3)", "Drugi warunek daje x = y; wtedy 3x = 9."],
  ],
  "ciag-arytmetyczny": [
    ["W ciągu 4, 7, 10, ... różnica r wynosi:", ["3", "4", "7"], "3", "Każdy kolejny wyraz jest większy o 3."],
    ["Dla a₁ = 10 i r = −2 oblicz a₅.", ["0", "2", "4"], "2", "a₅ = 10 + 4 · (−2) = 2."],
  ],
  "trygonometria-trojkata": [
    ["Przyprostokątna przyległa ma 4, przeciwprostokątna 5. Ile wynosi cosinus kąta?", ["3/5", "4/5", "5/4"], "4/5", "Cosinus to przyprostokątna przyległa podzielona przez przeciwprostokątną."],
    ["W trójkącie 3–4–5 tangens kąta naprzeciw boku 3 wynosi:", ["3/4", "4/3", "3/5"], "3/4", "Tangens to bok naprzeciw kąta podzielony przez drugą przyprostokątną."],
  ],
  "twierdzenie-o-reszcie": [
    ["Jaka jest reszta z dzielenia P(x)=x²+1 przez x−2?", ["2", "4", "5"], "5", "Reszta to P(2) = 2² + 1 = 5."],
    ["Kiedy x+3 jest czynnikiem P(x)?", ["Gdy P(3)=0", "Gdy P(−3)=0", "Gdy P(0)=3"], "Gdy P(−3)=0", "x+3 = x−(−3), więc sprawdzamy P(−3)."],
  ],
  "wzory-viete": [
    ["Jaka jest suma pierwiastków x² + 6x + 5 = 0?", ["−6", "5", "6"], "−6", "Dla x² + px + q suma wynosi −p."],
    ["Jaki jest iloczyn pierwiastków x² − 2x − 8 = 0?", ["−8", "−2", "8"], "−8", "Iloczyn pierwiastków jest równy wyrazowi wolnemu q."],
  ],
  "nierownosci-wielomianowe": [
    ["Rozwiąż (x + 1)(x − 3) ≥ 0.", ["x ≤ −1 lub x ≥ 3", "−1 ≤ x ≤ 3", "x < −1 lub x > 3"], "x ≤ −1 lub x ≥ 3", "Iloczyn jest nieujemny na zewnątrz miejsc zerowych, wraz z końcami."],
    ["Gdzie x(x − 4) < 0?", ["x < 0", "0 < x < 4", "x > 4"], "0 < x < 4", "Iloczyn zmienia znak między zerami 0 i 4."],
  ],
  "ciag-geometryczny": [
    ["Jaki iloraz ma ciąg 3, 6, 12, 24?", ["2", "3", "6"], "2", "Każdy wyraz dzielony przez poprzedni daje 2."],
    ["Dla a₁ = 81 i q = 1/3 oblicz a₃.", ["9", "27", "243"], "9", "a₃ = 81 · (1/3)² = 9."],
  ],
  "procent-skladany": [
    ["1000 zł rośnie o 20% przez dwa okresy. Jaka jest kwota?", ["1200 zł", "1400 zł", "1440 zł"], "1440 zł", "1000 · 1,2² = 1440."],
    ["Kapitał maleje co roku o 10%. Jaki mnożnik stosujemy w każdym roku?", ["0,1", "0,9", "1,1"], "0,9", "Po spadku o 10% zostaje 90%, czyli mnożymy przez 0,9."],
  ],
  "pole-trojkata": [
    ["Podstawa ma 10 cm, wysokość 7 cm. Oblicz pole.", ["17 cm²", "35 cm²", "70 cm²"], "35 cm²", "P = 1/2 · 10 · 7."],
    ["Boki 4 i 6 tworzą kąt 30°. Jakie jest pole?", ["6", "12", "24"], "6", "P = 1/2 · 4 · 6 · sin 30° = 12 · 1/2 = 6."],
  ],
  "odleglosc-punktow": [
    ["Jaka jest odległość między (−1, 2) i (2, 2)?", ["2", "3", "4"], "3", "Punkty mają tę samą współrzędną y, a różnica x wynosi 3."],
    ["Odległość punktów (0,0) i (6,8) wynosi:", ["10", "12", "14"], "10", "√(6² + 8²) = √100 = 10."],
  ],
  "objetosc-walca": [
    ["Walec ma promień 1 cm i wysokość 8 cm. Jaka jest jego objętość?", ["8π cm³", "9π cm³", "16π cm³"], "8π cm³", "Korzystamy ze wzoru V = πr²h, więc V = π · 1² · 8 = 8π cm³."],
    ["Po podwojeniu promienia walca przy tej samej wysokości objętość:", ["rośnie 2 razy", "rośnie 4 razy", "rośnie 8 razy"], "rośnie 4 razy", "Promień występuje we wzorze w drugiej potędze."],
  ],
  "tozsamosci-trygonometryczne": [
    ["Jeśli cos α = 3/5 i α jest ostry, sin α wynosi:", ["2/5", "4/5", "5/3"], "4/5", "sin² α = 1 − 9/25 = 16/25."],
    ["Uprość sin² α + cos² α.", ["0", "1", "2"], "1", "Jest to podstawowa jedynka trygonometryczna."],
  ],
  "rownanie-okregu": [
    ["Jaki promień ma x² + y² = 25?", ["5", "25", "50"], "5", "Prawa strona to r², więc r = 5."],
    ["Jaki środek ma (x−4)² + (y+2)² = 7?", ["(4,−2)", "(−4,2)", "(4,2)"], "(4,−2)", "Współrzędne środka mają znaki przeciwne do znaków w nawiasach."],
  ],
  "twierdzenie-sinusow": [
    ["Jeśli a/sin A = 10 i sin B = 0,7, to b wynosi:", ["7", "10", "14"], "7", "b/sin B = 10, więc b = 10 · 0,7."],
    ["Który kąt parujemy z bokiem a w twierdzeniu sinusów?", ["kąt naprzeciw a", "kąt przy a", "najmniejszy kąt"], "kąt naprzeciw a", "Każdy bok łączymy z sinusem kąta leżącego naprzeciw niego."],
  ],
  "regula-mnozenia": [
    ["Są 2 drogi do parku i 5 dróg z parku do kina. Ile tras przez park?", ["7", "10", "25"], "10", "Każdą z 2 pierwszych dróg łączymy z 5 drugimi."],
    ["Kod ma jedną literę z {A,B,C} i jedną cyfrę z {1,2}. Ile kodów?", ["5", "6", "9"], "6", "Są 3 · 2 = 6 par."],
  ],
  "prawdopodobienstwo-klasyczne": [
    ["Losujesz liczbę od 1 do 10. Jakie jest P(liczby 10)?", ["1/10", "1/5", "1/2"], "1/10", "Jeden wynik sprzyjający na dziesięć możliwych."],
    ["Rzucasz monetą. Jakie jest P(orła)?", ["0", "1/2", "1"], "1/2", "Jeden z dwóch jednakowo możliwych wyników to orzeł."],
  ],
  "srednia-i-mediana": [
    ["Jaka jest mediana danych 1, 3, 8, 9, 12?", ["3", "8", "9"], "8", "Po uporządkowaniu środkową, trzecią wartością jest 8."],
    ["Średnia trzech liczb wynosi 6. Jaka jest ich suma?", ["2", "9", "18"], "18", "Suma to średnia pomnożona przez liczbę danych: 6 · 3."],
  ],
  "optymalizacja-paraboli": [
    ["Dla jakiego x funkcja −2x² + 8x ma maksimum?", ["1", "2", "4"], "2", "x wierzchołka to −8/(2 · −2) = 2."],
    ["Jaka jest maksymalna wartość −x² + 4x + 1?", ["4", "5", "6"], "5", "Wierzchołek jest dla x=2, a f(2)=−4+8+1=5."],
  ],
  "procenty-na-maturze": [
    ["Cena 80 zł wzrosła o 25%. Ile wynosi teraz?", ["90 zł", "100 zł", "105 zł"], "100 zł", "25% z 80 to 20, więc nowa cena wynosi 100 zł."],
    ["Po rabacie 20% cena wynosi 160 zł. Jaka była wcześniej?", ["180 zł", "192 zł", "200 zł"], "200 zł", "160 zł to 80% ceny, więc 160 : 0,8 = 200."],
  ],
  "kombinacje": [
    ["Na ile sposobów wybierzesz 3 osoby z 5?", ["10", "15", "60"], "10", "C(5,3) = C(5,2) = 10."],
    ["Czy kolejność wybranych osób ma znaczenie w kombinacji?", ["Tak", "Nie", "Tylko dla dwóch osób"], "Nie", "Kombinacje opisują wybór bez uwzględniania kolejności."],
  ],
  "prawdopodobienstwo-warunkowe": [
    ["Wiadomo, że karta jest figurą: waletem, damą lub królem. Jakie jest P(króla)?", ["1/4", "1/3", "1/2"], "1/3", "Wśród figur każdego koloru jest jeden król na trzy rodzaje figur."],
    ["Jeśli A∩B ma prawdopodobieństwo 0,2, a P(B)=0,5, to P(A|B) wynosi:", ["0,1", "0,4", "0,7"], "0,4", "P(A|B)=P(A∩B)/P(B)=0,2/0,5."],
  ],
  "pochodna-funkcji": [
    ["Jaka jest pochodna f(x)=4x³?", ["4x²", "12x²", "12x³"], "12x²", "Mnożymy przez wykładnik 3 i zmniejszamy go o 1."],
    ["Dla f(x)=x²−5 ile wynosi f′(3)?", ["1", "6", "9"], "6", "f′(x)=2x, więc f′(3)=6."],
  ],
};
