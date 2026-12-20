# MatmaStart na iOS i Android

Natywny klient React Native/Expo korzystający z tego samego produkcyjnego API i banku treści co `matmastart.pl`.

## Obecny zakres

- wybór jednej z klas 1–8,
- lista działów i lekcji pobierana z API,
- pełna treść lekcji,
- adaptacyjna sesja 10 ćwiczeń,
- podpowiedzi, sprawdzanie odpowiedzi i wyjaśnienia,
- wynik sesji,
- logowanie do wspólnego konta (w tym kod administratora),
- automatyczny zapis prób, ukończenia lekcji, punktów i miejsca wznowienia,
- profil z aktualnymi statystykami i ostatnimi lekcjami,
- Laboratorium z 9 interaktywnymi pomocami znanymi ze strony,
- plan nauki na dziś i szybkie przejście do wskazanego zadania,
- Dziennik błędów z poprawianiem i oznaczaniem opanowanych tematów,
- kolekcja medali, wyróżnione odznaki, punkty i poziomy,
- gwiazdka za każde poprawne zadanie oraz natychmiastowy komunikat o nowym medalu,
- konfiguracja iOS `pl.matmastart.app` i gotowe profile EAS Build.

Laboratorium otwiera dokładnie ten sam zestaw narzędzi co strona, dlatego nowe narzędzia opublikowane w serwisie są od razu dostępne także w aplikacji.

## Uruchomienie

```bash
cd mobile
npm install
npm start
```

Zeskanuj kod QR aplikacją Expo Go na iPhonie. Adres API można zmienić przez `EXPO_PUBLIC_API_URL`; domyślnie aplikacja używa `https://api.matmastart.pl`.

## Weryfikacja

```bash
npm test
npm run typecheck
npm run doctor
npm run export:ios
```

## Kompilacja iOS w EAS

Po zalogowaniu do konta Expo i Apple Developer:

```bash
npx eas-cli@latest login
npx eas-cli@latest build --platform ios --profile preview
npx eas-cli@latest build --platform ios --profile production
npx eas-cli@latest submit --platform ios --profile production
```

Przed wysłaniem do App Store trzeba wykonać testy na fizycznym iPhonie, przygotować zrzuty ekranów i uzupełnić formularze prywatności w App Store Connect.

