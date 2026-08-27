# Checklista testów po wdrożeniu Matma Start

Checklistę wykonuj po pierwszym uruchomieniu produkcji, po każdym wdrożeniu oraz po odtworzeniu bazy. Przy zwykłej aktualizacji wystarczy część „Kontrola krytyczna”. Przed pierwszą publikacją i po zmianach logowania, konfiguracji infrastruktury, poczty, bazy albo uprawnień wykonaj również „Pełną kontrolę”.

Nie używaj prawdziwego konta ucznia. Załóż osobne konta testowe i usuń je po zakończeniu. Nie wklejaj tokenów, haseł, ciasteczek ani adresów dzieci do zgłoszeń i logów.

## Karta wdrożenia

- [ ] Data i godzina: `____________________`
- [ ] Osoba testująca: `____________________`
- [ ] Wdrożony pełny SHA: `________________________________________`
- [ ] Poprzedni działający SHA: `________________________________________`
- [ ] Nazwa kopii wykonanej przed wdrożeniem: `____________________`
- [ ] Wynik końcowy: `GO / NO-GO / WYCOFANO`
- [ ] Uwagi lub numer zgłoszenia: `____________________`

`P0` oznacza błąd blokujący publikację albo wymagający natychmiastowego wycofania. `P1` musi zostać rozwiązany przed szerszym udostępnieniem strony.

## 1. Kontrola krytyczna po każdym wdrożeniu — około 10 minut

### Stan serwera

Na serwerze, jako użytkownik `matmastart`:

```bash
cd /srv/matma-start
./scripts/validate-config.sh
docker compose --env-file server.env --env-file release.env -f compose.yaml ps
systemctl is-active matma-start.service
systemctl is-active matma-start-backup.timer
systemctl list-timers matma-start-backup.timer
```

- [ ] `validate-config.sh` kończy się bez błędu. `P0`
- [ ] `database`, `backend`, `frontend` i `caddy` działają; usługi z kontrolą zdrowia mają stan `healthy`. `P0`
- [ ] `matma-start.service` i timer kopii są aktywne. `P0`
- [ ] `release.env` zawiera SHA zapisany w karcie wdrożenia, a nie przypadkowy `latest`. `P0`
- [ ] Obciążenie dysku, pamięci i CPU nie jest bliskie limitom.

### Publiczne adresy i HTTPS

```bash
curl --fail --silent --show-error https://matmastart.pl/ >/dev/null
curl --fail --silent --show-error https://api.matmastart.pl/actuator/health
curl --silent --show-error --output /dev/null --write-out '%{http_code} %{redirect_url}\n' http://matmastart.pl/
curl --silent --show-error --output /dev/null --write-out '%{http_code} %{redirect_url}\n' https://www.matmastart.pl/
```

- [ ] `https://matmastart.pl` otwiera się bez ostrzeżenia certyfikatu. `P0`
- [ ] `/actuator/health` odpowiada `200` i `{"status":"UP"}` bez szczegółów infrastruktury. `P0`
- [ ] HTTP przekierowuje na HTTPS, a `www.matmastart.pl` na główną domenę. `P1`
- [ ] Certyfikat obejmuje `matmastart.pl`, `www.matmastart.pl` i `api.matmastart.pl`. `P0`
- [ ] W narzędziach przeglądarki nie ma żądań do `localhost`, portu `3000` ani `8080`. `P0`
- [ ] Konsola przeglądarki nie pokazuje błędów CORS, CSP ani powtarzających się błędów JavaScript. `P1`

### Najważniejszy przepływ użytkownika

- [ ] Strona główna, wybór klasy i przykładowa lekcja otwierają się na komputerze i telefonie. `P0`
- [ ] Logowanie testowego ucznia działa, a odświeżenie strony nie wylogowuje użytkownika. `P0`
- [ ] Uczeń może rozwiązać zadanie; punkty, postęp i wpis w Zeszycie błędów zapisują się po odświeżeniu. `P0`
- [ ] Wylogowanie usuwa dostęp do profilu; przycisk „Wstecz” nie przywraca aktywnej sesji. `P0`
- [ ] Niezalogowana osoba nie może wejść na `/profil`, a zwykły uczeń nie może wejść na `/admin`. `P0`

### Logi po wdrożeniu

```bash
docker compose --env-file server.env --env-file release.env -f compose.yaml logs --since=15m --tail=300
journalctl -u matma-start.service --since '20 minutes ago' --no-pager
```

- [ ] Nie ma pętli restartów, błędów migracji Flyway, połączenia z MySQL, SMTP ani certyfikatów. `P0`
- [ ] Logi nie zawierają haseł, pełnych tokenów, ciasteczek sesji, nagłówka `Authorization` ani treści plików z `secrets/`. `P0`
- [ ] Nie pojawił się nagły ciąg odpowiedzi `401`, `403`, `429` albo `5xx`. `P1`

## 2. Pełna kontrola przed pierwszą publikacją

### DNS, sieć i nagłówki

```bash
dig +short A matmastart.pl
dig +short A www.matmastart.pl
dig +short A api.matmastart.pl
curl --silent --show-error --dump-header - --output /dev/null https://matmastart.pl/
curl --silent --show-error --dump-header - --output /dev/null https://api.matmastart.pl/actuator/health
```

- [ ] Wszystkie rekordy `A` wskazują na właściwy VPS; nie ma błędnego `AAAA`. `P0`
- [ ] Publiczne są tylko potrzebne porty: SSH oraz `80/443`; MySQL, frontend i backend nie są dostępne bezpośrednio z Internetu. `P0`
- [ ] Frontend zwraca aktywny `Content-Security-Policy`, `Referrer-Policy`, `Permissions-Policy`, `X-Content-Type-Options` i `X-Frame-Options`. `P1`
- [ ] CSP w produkcji nie jest wyłącznie `Report-Only` i nie zawiera `localhost` ani `127.0.0.1`. `P0`
- [ ] Backend dopuszcza CORS z `https://matmastart.pl`, ale odrzuca obce domeny oraz localhost. `P0`

### Strony publiczne i SEO

- [ ] Działają: `/`, `/klasa/4`, `/dzial/g4-fractions` i `/lekcja/l4-fractions-basics`.
- [ ] Działają `/robots.txt` i `/sitemap.xml`; mapa używa wyłącznie `https://matmastart.pl` i zawiera klasy, działy oraz lekcje. `P1`
- [ ] Tytuł, opis, canonical i dane Schema.org są poprawne na stronie głównej oraz przykładowej klasie, dziale i lekcji. `P1`
- [ ] `/polityka-prywatnosci` i `/regulamin` są dostępne, zawierają aktualny kontakt i nie mają tekstu `[UZUPEŁNIJ...]`. `P0`
- [ ] Strony prywatne, logowanie, rejestracja, reset hasła i panel administratora nie są przeznaczone do indeksowania. `P1`
- [ ] Nie ma uszkodzonych linków ani zasobów zwracających `404` na najważniejszych stronach.

### Rejestracja i poczta — konto 16+

Użyj nowego adresu kontrolowanego przez testera.

- [ ] Rejestracja wymaga deklaracji wieku oraz akceptacji regulaminu i polityki prywatności. `P0`
- [ ] Wiadomość aktywacyjna dochodzi, ma poprawnego nadawcę i prowadzi do domeny `https://matmastart.pl`, nigdy do localhost. `P0`
- [ ] Link aktywacyjny działa tylko raz; ponowne użycie jest bezpiecznie odrzucane. `P1`
- [ ] Konto przed aktywacją nie może się zalogować, a po aktywacji może. `P0`
- [ ] Ponowne wysłanie aktywacji działa i nie ujawnia, czy podany e-mail istnieje. `P0`

### Rejestracja ucznia poniżej 16 lat

- [ ] Formularz wymaga adresu rodzica lub opiekuna i jasno informuje o zgodzie. `P0`
- [ ] Wiadomość trafia do opiekuna i opisuje, czego dotyczy zgoda. `P0`
- [ ] Bez zgody konto pozostaje nieaktywne; po jednorazowym zatwierdzeniu można się zalogować. `P0`
- [ ] Profil oznacza konto jako zarządzane przez opiekuna i nie ujawnia danych publicznie. `P0`

### Hasło, sesja i prywatność

- [ ] Formularze wymagają hasła zgodnego z aktualną polityką minimum 12 znaków.
- [ ] „Nie pamiętam hasła” zwraca neutralny komunikat zarówno dla istniejącego, jak i nieistniejącego adresu. `P0`
- [ ] Wiadomość resetu dochodzi, prowadzi do HTTPS i pozwala jednokrotnie ustawić nowe hasło. `P0`
- [ ] Po zmianie hasła stare hasło i poprzednie sesje przestają działać. `P0`
- [ ] Własna zmiana hasła pokazuje błędy przy formularzu, a nie poza sekcją bezpieczeństwa.
- [ ] Cookie `__Host-MATMASTART_SESSION` ma `Secure`, `HttpOnly`, `SameSite=Lax`, ścieżkę `/` i nie ma atrybutu `Domain`. `P0`
- [ ] Cookie CSRF ma `Secure` i `SameSite=Lax`; żądanie modyfikujące bez prawidłowego tokenu CSRF jest odrzucane. `P0`
- [ ] Po czasie bezczynności ustawionym w `SESSION_TIMEOUT` sesja wygasa.
- [ ] Eksport danych pobiera dane zalogowanego konta bez hasła i tokenów. `P1`
- [ ] Usunięcie specjalnego konta testowego usuwa dostęp i jego dane. Test wykonaj dopiero po pozostałych kontrolach. `P0`

### Nauka i trwałość danych

- [ ] Wybór klasy 1–8 działa, a zmiana klasy nie usuwa wcześniejszych wyników.
- [ ] Co najmniej jedna lekcja każdej klasy otwiera się bez błędu.
- [ ] Odpowiedź poprawna i błędna są oceniane prawidłowo; nie można naliczać punktów przez zwykłe wielokrotne odświeżanie. `P0`
- [ ] Postęp lekcji, punkty, medal, diagnoza oraz Zeszyt błędów pozostają po wylogowaniu i ponownym zalogowaniu. `P0`
- [ ] Dynamiczne statystyki na stronie głównej odpowiadają danym i nie psują strony przy chwilowym błędzie API.

### Administrator

- [ ] Logowanie administratora zawsze wymaga kodu e-mail. `P0`
- [ ] Błędny i wygasły kod są odrzucane; poprawny kod działa tylko raz. `P0`
- [ ] Drugie logowanie administratora wygasza pierwszą sesję zgodnie z `ADMIN_MAX_SESSIONS=1`. `P0`
- [ ] Panel pokazuje użytkowników i treści, a zwykłe konto otrzymuje odmowę dostępu. `P0`
- [ ] Edycję treści sprawdź na specjalnej lekcji testowej; upewnij się, że zmiana jest widoczna po odświeżeniu, a następnie ją cofnij.
- [ ] Administrator nie może przypadkowo usunąć własnego aktywnego konta ani obejść wymaganego kodu.

### Limity ataków

Testuj tylko na kontach i adresach testowych. Nie wykonuj równocześnie z testami innych osób.

- [ ] Kolejne błędne logowania kończą się kontrolowanym `429`, a prawidłowe konto nie zostaje trwale zablokowane. `P0`
- [ ] Limity `429` działają dla resetu hasła, ponownej aktywacji, rejestracji, kodu administratora i sprawdzania odpowiedzi. `P0`
- [ ] Odpowiedzi dla istniejącego i nieistniejącego e-maila nie ujawniają istnienia konta tekstem ani zauważalnie różnym czasem. `P1`
- [ ] Po upływie skonfigurowanego okna konto testowe znów może wykonać operację.

### Monitoring i alerty

- [ ] Publiczny `/actuator/health` i strona główna są monitorowane spoza VPS-a; bezpłatny harmonogram startowy sprawdza je co około 5 minut, a awaria tworzy przypisany alert. `P0`
- [ ] `/actuator/prometheus` bez tokenu zwraca `401`; przed późniejszym podłączeniem pełnego systemu metryk sprawdź, że prawidłowy token daje `200`. `P1`
- [ ] Przed zwiększeniem ruchu ponad mały start podłącz alerty metryk na błędy wysyłki poczty i wzrost nieudanych logowań. `P1`
- [ ] Ręczne uruchomienie `Monitor production` z `simulate_failure=true` tworzy alert przypisany właścicielowi, a kolejny udany przebieg go zamyka. `P1`
- [ ] Rotacja logów działa, a zajętość dysku nie rośnie bez ograniczenia.

### Kopie bazy

```bash
cd /srv/matma-start
backup_file="$(./scripts/backup.sh)"
./scripts/restore.sh "$backup_file" --verify-only
ls -lh "$backup_file" "$backup_file.sha256"
```

- [ ] Ręczna kopia kończy się powodzeniem, a `--verify-only` potwierdza gzip i SHA-256. `P0`
- [ ] Timer ma następne zaplanowane uruchomienie, a ostatnie wykonanie nie zakończyło się błędem. `P0`
- [ ] Kopia `.sql.gz` i odpowiadająca `.sha256` są automatycznie przesyłane do magazynu poza VPS. `P0` przed publicznym startem
- [ ] `verify-offsite-backup.sh` pobiera najnowszą kopię i poprawnie odtwarza ją w tymczasowej bazie MySQL bez sieci. `P0`
- [ ] Hasło szyfrowania repozytorium restic zapisano w menedżerze haseł poza VPS-em. `P0`

### Urządzenia i dostępność

- [ ] Chrome/Edge oraz Firefox: strona główna, rejestracja, logowanie, lekcja i profil.
- [ ] Telefon o szerokości około 360 px: brak poziomego przewijania, nachodzącego menu i uciętych formularzy. `P1`
- [ ] Powiększenie 200% nadal pozwala korzystać z nawigacji i formularzy.
- [ ] Formularze można obsłużyć klawiaturą, fokus jest widoczny, a komunikaty błędów są czytane przez technologie asystujące. `P1`

## 3. Sprzątanie po testach

- [ ] Usuń konta, lekcje i dane utworzone wyłącznie do testów.
- [ ] Usuń wiadomości z linkami aktywacyjnymi/resetującymi ze współdzielonych skrzynek testowych.
- [ ] Nie usuwaj kopii wykonanej przed wdrożeniem do czasu zakończenia okresu obserwacji.
- [ ] Przez minimum 30 minut obserwuj health, `5xx`, restarty, błędy SMTP i zajętość zasobów.
- [ ] Uzupełnij wynik w karcie wdrożenia.

## 4. Decyzja GO / NO-GO i wycofanie

Publikacja ma status `GO` wyłącznie wtedy, gdy wszystkie punkty `P0` są zaliczone. `NO-GO` oznacza pozostawienie poprzedniej wersji lub strony niedostępnej publicznie do czasu poprawki. Nie próbuj naprawiać produkcyjnej bazy ręcznymi poleceniami SQL bez kopii i opisanej procedury.

Wycofanie kodu do poprzedniego, zapisanego SHA:

```bash
cd /srv/matma-start
./scripts/deploy.sh POPRZEDNI_40_ZNAKOWY_SHA
```

Jeżeli problem dotyczy danych, nie zakładaj, że wycofanie obrazu cofnie migrację bazy. Najpierw zabezpiecz aktualny stan, sprawdź wybraną kopię przez `--verify-only`, a następnie postępuj zgodnie z procedurą odtworzenia w `README.md`. Po wycofaniu ponownie wykonaj całą kontrolę krytyczną.
