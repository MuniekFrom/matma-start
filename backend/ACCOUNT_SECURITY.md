# Bezpieczeństwo kont i poczta

W trybie lokalnym wysyłka jest domyślnie wyłączona. Link weryfikacyjny, link resetowania hasła lub kod administratora pojawi się w konsoli backendu pod nagłówkiem `LOKALNY PODGLĄD POCZTY`.

Do prawdziwej wysyłki skopiuj `.env.example` jako `.env`, ustaw `MAIL_ENABLED=true` i uzupełnij przede wszystkim `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` oraz `APP_FRONTEND_URL`. Backend automatycznie wczytuje `backend/.env` także wtedy, gdy uruchamiasz go z katalogu głównego repozytorium. Plik jest ignorowany przez Git. Hasła SMTP nie należy wpisywać do `application.properties`, commitować ani wklejać do rozmowy.

Zmienne środowiskowe systemu lub konfiguracji uruchomieniowej IntelliJ nadal mogą nadpisać wartości z `.env`. Po każdej zmianie konfiguracji poczty uruchom backend ponownie.

Dla Gmaila użyj `smtp.gmail.com`, portu `587`, TLS oraz 16-znakowego hasła aplikacji Google. Zwykłe hasło do Gmaila jest niewłaściwe. Konto Google musi mieć włączoną weryfikację dwuetapową. `MAIL_USERNAME` i `MAIL_FROM` powinny wskazywać ten sam adres Gmail.

Przy pierwszym uruchomieniu z `MAIL_ENABLED=true` ustaw również `MAIL_TEST_CONNECTION=true`. Spring sprawdzi połączenie i zatrzyma start z czytelnym błędem, jeśli host, port, TLS lub dane logowania są niepoprawne. Po poprawnym teście można ustawić `false`. Połączenia SMTP mają 10-sekundowe limity czasu, dzięki czemu rejestracja nie będzie wisiała bez końca przy niedostępnym serwerze.

Test ręczny:

1. Uruchom backend i frontend ponownie.
2. Otwórz `GET /api/auth/mail-status` — oczekiwana odpowiedź zawiera `"deliveryEnabled": true`.
3. W rejestracji wybierz wariant 16+ i kliknij link z wiadomości „Potwierdź adres e-mail”.
4. Sprawdź także wariant poniżej 16 lat: podaj e-mail opiekuna, otwórz wiadomość „Zatwierdź konto ucznia”, zaakceptuj trzy potwierdzenia i dopiero potem zaloguj się nickiem ucznia.
5. Na ekranie logowania wybierz „Nie pamiętam hasła”, podaj adres konta albo opiekuna i użyj jednorazowego linku resetującego.
6. Sprawdź także folder spam. Ponowna wysyłka ma minutowy limit, link aktywacyjny i link zgody działają 24 godziny, a link zmiany hasła 30 minut.

Link weryfikacyjny jest ważny 24 godziny, link zmiany hasła 30 minut, a kod administratora 10 minut. Tokeny są jednorazowe i w bazie zapisujemy wyłącznie ich skróty kryptograficzne.

Nowe konto wymaga deklaracji kategorii wieku bez podawania daty urodzenia. Dla osoby poniżej 16 lat nie zapisujemy e-maila dziecka: zapisujemy e-mail opiekuna, a konto pozostaje nieaktywne do chwili świadomego potwierdzenia zgody. Jeden adres opiekuna może obsługiwać więcej niż jedno konto ucznia. Reset hasła nie omija oczekującej zgody.

Po pięciu nieudanych próbach logowanie danego identyfikatora zostaje zablokowane na 15 minut. Zmiana hasła unieważnia wcześniejsze sesje użytkownika. Administrator może dodatkowo wymagać jednorazowego kodu e-mail przy każdym logowaniu.
