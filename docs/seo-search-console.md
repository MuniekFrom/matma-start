# Treści dla zapytań Search Console

Stan wdrożenia treści: 8 września 2026. Źródłem zakresu jest zrzut 10 zapytań przekazany przez właściciela strony. Nie są to prognozy pozycji ani gwarancja wyglądu wyników Google.

| Zapytanie | Istniejąca strona |
| --- | --- |
| dziesiątki i jedności klasa 2 | /lekcja/l2-tens-ones |
| środek symetrii | /lekcja/l8-center-symmetry |
| własności liczb naturalnych | /dzial/g5-natural-properties |
| co to jest cyfra jedności | /lekcja/l4-decimal-system |
| pierwiastki | /lekcja/l8-powers-roots-operations |
| co to jest odcinek | /lekcja/l4-lines-segments |
| płaszczyzna proste i półproste klasa 5 | /lekcja/l5-lines-angles |
| własności liczb naturalnych klasa 5 | /dzial/g5-natural-properties |
| równania klasa 7 | /lekcja/l7-solve-linear-equations |
| liczby dodatnie i ujemne | /lekcja/l5-negative-number-line |

## Edycja

`frontend/content/search-guides.json` przechowuje dopasowane tytuły, opisy, nagłówki, wprowadzenia, wyjaśnienia, 27 dodatkowych zadań z rozwiązaniami, pytania i linki do powiązanych materiałów. Fraza „pierwiastki” jest rozwinięta w konkretny temat z klasy 8. Oba zapytania o własności liczb naturalnych obsługuje jeden dział.

Treści są dodatkiem utrzymywanym w kodzie. Nie zmieniają rekordów w bazie i nie wymagają ponownego importu programu nauczania ani zmian w panelu administratora. Na wskazanych stronach nagłówek, wprowadzenie i metadane pochodzą z katalogu; pozostałe materiały oraz interaktywne ćwiczenia nadal pochodzą z API. Zmiana tytułu lekcji w panelu nie zastępuje dedykowanego tytułu SEO.

Lekcje i działy pobierają dane na serwerze. W odpowiedzi HTML znajdują się treści, rozwijane rozwiązania oraz linki także przed uruchomieniem JavaScript. Wspólny komponent `SearchGuideContent` jest serwerowy; interaktywna część lekcji pozostaje w `LessonView`. Nie tworzymy nowych adresów ani duplikatów stron. Dotychczasowa mapa witryny obejmuje istniejące adresy.

Gdy API nie dostarczy materiału, strona zachowuje metadane `noindex` i komunikat niedostępności, bez publikowania osieroconego dodatku.

## Weryfikacja i publikacja

- Backend: `mvnw.cmd -B test` (Linux: `./mvnw -B test`).
- Frontend: ustaw `NEXT_PUBLIC_SITE_URL=https://matmastart.pl` i `NEXT_PUBLIC_API_URL=https://api.matmastart.pl`, następnie wykonaj `npm test` i `npm run lint`.
- Testy HTML sprawdzają wszystkie dziewięć stron, widoczny tekst poza skryptami, pojedynczy H1, canonical, metadane społecznościowe, zgodność LearningResource, rozwiązania, linki oraz zachowanie przy awarii API.
- Push na `main` uruchamia istniejący workflow `Test, build and deploy production`. Zakończenie etapu `deploy` oraz odczyt treści z oficjalnych adresów potwierdzają publikację. Sam push nie jest potwierdzeniem wdrożenia.
- Zmiany w wynikach Google zależą od ponownego odczytania stron. Podstawy: https://developers.google.com/search/docs/fundamentals/seo-starter-guide.
