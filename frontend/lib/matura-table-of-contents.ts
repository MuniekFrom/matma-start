import type { MaturaLevel } from "./matura-curriculum.ts";

export type MaturaChapter = {
  id: string;
  title: string;
  description: string;
  lessonSlugs: string[];
};

type GradeContents = Record<MaturaLevel, MaturaChapter[]>;

export const maturaTableOfContents: Record<1 | 2 | 3 | 4, GradeContents> = {
  1: {
    podstawa: [
      { id: "liczby-zbiory", title: "Liczby rzeczywiste i zbiory", description: "Zbiory, przedziały, potęgi, pierwiastki, logarytmy i procenty.", lessonSlugs: ["zbiory-i-operacje", "przedzialy-liczbowe", "potegi-i-pierwiastki", "logarytm-jako-wykladnik", "procenty-i-zmiany"] },
      { id: "rownania-nierownosci", title: "Równania i nierówności", description: "Przekształcanie zależności i zapisywanie zbiorów rozwiązań.", lessonSlugs: ["rownania-liniowe", "nierownosci-liniowe"] },
      { id: "funkcje", title: "Funkcje", description: "Odczytywanie wykresów oraz funkcja liniowa i kwadratowa.", lessonSlugs: ["odczytywanie-wykresow-funkcji", "funkcja-liniowa", "funkcja-kwadratowa"] },
    ],
    rozszerzenie: [
      { id: "wartosc-bezwzgledna", title: "Wartość bezwzględna", description: "Równania i nierówności interpretowane jako odległość na osi.", lessonSlugs: ["wartosc-bezwzgledna", "nierownosci-z-wartoscia-bezwzgledna"] },
      { id: "logarytmy", title: "Logarytmy — poziom rozszerzony", description: "Zmiana podstawy oraz równania z warunkiem dziedziny.", lessonSlugs: ["zmiana-podstawy-logarytmu", "rownania-logarytmiczne"] },
      { id: "parametry", title: "Parametry w funkcji kwadratowej", description: "Pierwiastki, wyróżnik i liczba rozwiązań zależna od parametru.", lessonSlugs: ["parametr-w-trojmianie", "parametr-funkcji-kwadratowej"] },
    ],
  },
  2: {
    podstawa: [
      { id: "algebra", title: "Algebra i wielomiany", description: "Wzory skróconego mnożenia, wielomiany, wyrażenia wymierne i równania kwadratowe.", lessonSlugs: ["wzory-skroconego-mnozenia", "dzialania-na-wielomianach", "wyrazenia-wymierne", "rownania-kwadratowe"] },
      { id: "uklady-ciagi", title: "Układy równań i ciągi", description: "Układy liniowe oraz wprowadzenie do ciągu arytmetycznego.", lessonSlugs: ["uklady-rownan", "ciag-arytmetyczny"] },
      { id: "geometria-dane", title: "Geometria, trygonometria i dane", description: "Podobieństwo, koło, trójkąt prostokątny oraz statystyka opisowa.", lessonSlugs: ["podobienstwo-trojkatow", "okrag-i-kolo", "trygonometria-trojkata", "statystyka-opisowa"] },
    ],
    rozszerzenie: [
      { id: "wielomiany", title: "Wielomiany — poziom rozszerzony", description: "Pierwiastki, reszta z dzielenia, wzory Viète’a i nierówności.", lessonSlugs: ["twierdzenie-o-reszcie", "wzory-viete"] },
      { id: "rownania-parametry", title: "Równania i parametry", description: "Równania wielomianowe, nierówności oraz układy zależne od parametru.", lessonSlugs: ["rownania-wielomianowe", "nierownosci-wielomianowe", "uklady-rownan-z-parametrem"] },
      { id: "trygonometria", title: "Równania trygonometryczne", description: "Rozwiązania na okręgu i analiza znaku funkcji trygonometrycznych.", lessonSlugs: ["rownania-trygonometryczne"] },
    ],
  },
  3: {
    podstawa: [
      { id: "ciagi-procenty", title: "Ciągi i procent składany", description: "Ciągi arytmetyczne i geometryczne, ich sumy oraz modele procentowe.", lessonSlugs: ["ciag-geometryczny", "suma-ciagu-arytmetycznego", "suma-ciagu-geometrycznego", "procent-skladany"] },
      { id: "geometria-analityczna", title: "Geometria analityczna i planimetria", description: "Prosta, odległość punktów i pole trójkąta.", lessonSlugs: ["rownanie-prostej", "odleglosc-punktow", "pole-trojkata"] },
      { id: "stereometria", title: "Stereometria", description: "Objętości graniastosłupów, ostrosłupów i walców.", lessonSlugs: ["objetosc-graniastoslupa", "objetosc-ostroslupa", "objetosc-walca"] },
    ],
    rozszerzenie: [
      { id: "ciagi-rekurencyjne", title: "Ciągi rekurencyjne", description: "Budowanie ciągu na podstawie poprzednich wyrazów.", lessonSlugs: ["ciagi-rekurencyjne"] },
      { id: "trygonometria-planimetria", title: "Trygonometria i planimetria", description: "Tożsamości, twierdzenie sinusów i styczna do okręgu.", lessonSlugs: ["tozsamosci-trygonometryczne", "twierdzenie-sinusow", "styczna-do-okregu"] },
      { id: "analityczna-przestrzenna", title: "Geometria analityczna i przestrzenna", description: "Równanie okręgu oraz przekroje brył.", lessonSlugs: ["rownanie-okregu", "przekroje-bryl"] },
    ],
  },
  4: {
    podstawa: [
      { id: "funkcje-powtorka", title: "Funkcje, równania i procenty — powtórka", description: "Dziedzina, wykresy, równania wykładnicze, procenty i optymalizacja z parabolą.", lessonSlugs: ["powtorka-funkcje", "rownania-wykladnicze", "procenty-na-maturze", "optymalizacja-paraboli"] },
      { id: "kombinatoryka-prawdopodobienstwo", title: "Kombinatoryka i prawdopodobieństwo", description: "Reguły zliczania, zdarzenia losowe oraz opis danych.", lessonSlugs: ["regula-mnozenia", "kombinatoryka-podstawowa", "prawdopodobienstwo-klasyczne", "srednia-i-mediana", "odchylenie-standardowe"] },
      { id: "stereometria", title: "Stereometria — powtórka maturalna", description: "Pola i objętości podstawowych brył.", lessonSlugs: ["stereometria-powtorka"] },
    ],
    rozszerzenie: [
      { id: "kombinatoryka", title: "Kombinatoryka — poziom rozszerzony", description: "Kombinacje, permutacje i wariacje.", lessonSlugs: ["kombinacje", "permutacje-i-wariacje"] },
      { id: "prawdopodobienstwo", title: "Prawdopodobieństwo warunkowe", description: "Warunkowanie i aktualizowanie prawdopodobieństwa twierdzeniem Bayesa.", lessonSlugs: ["prawdopodobienstwo-warunkowe", "twierdzenie-bayesa"] },
      { id: "rachunek-rozniczkowy", title: "Pochodna i optymalizacja", description: "Pochodna funkcji, punkty krytyczne i zadania optymalizacyjne.", lessonSlugs: ["pochodna-funkcji", "optymalizacja-z-pochodna"] },
    ],
  },
};

export function chaptersForGrade(grade: number, level: MaturaLevel) {
  if (grade < 1 || grade > 4) return [];
  return maturaTableOfContents[grade as 1 | 2 | 3 | 4][level];
}