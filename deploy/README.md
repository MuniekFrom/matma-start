# Wdrożenie Matma Start na Ubuntu Server

Konfiguracja zakłada jeden VPS x86_64 z Ubuntu 24.04, minimum 2 vCPU, 4 GB RAM i 40 GB SSD. Publiczne są wyłącznie Caddy na portach 80/443; frontend, backend i MySQL działają w prywatnych sieciach Dockera. Skrypt włącza także UFW, blokowanie powtarzanych ataków na SSH i automatyczne aktualizacje bezpieczeństwa systemu Ubuntu.

## 1. DNS w OVH

Po otrzymaniu adresu IP serwera ustaw rekordy:

- `A` dla `matmastart.pl` → IPv4 serwera,
- `A` dla `www.matmastart.pl` → IPv4 serwera,
- `A` dla `api.matmastart.pl` → IPv4 serwera.

Rekordy `AAAA` dodawaj tylko wtedy, gdy VPS rzeczywiście ma działający publiczny IPv6. Caddy pobierze i będzie odnawiał certyfikaty HTTPS automatycznie po poprawnym ustawieniu DNS i otwarciu portów 80/443.

## 2. Jednorazowe przygotowanie VPS

Skopiuj katalog `deploy` na serwer i jako root uruchom:

```bash
cd deploy
sudo SSH_PORT=22 ./scripts/bootstrap-ubuntu.sh
```

Jeżeli SSH działa na innym porcie, podaj jego prawdziwy numer — błędny numer może odciąć dostęp przez zaporę.

## 3. Konfiguracja i sekrety

```bash
sudo -u matmastart cp /srv/matma-start/server.env.example /srv/matma-start/server.env
sudo -u matmastart nano /srv/matma-start/server.env
sudo chmod 600 /srv/matma-start/server.env /srv/matma-start/release.env
sudo -iu matmastart
cd /srv/matma-start
./scripts/init-secrets.sh
./scripts/validate-config.sh
```

`server.env` zawiera wyłącznie jawną konfigurację: domeny, adres nadawcy, limity i parametry zasobów. Dwie zmienne frontendu z prefiksem `NEXT_PUBLIC_` są wbudowywane w publiczny kod przeglądarki, dlatego nigdy nie wolno przechowywać w nich haseł ani tokenów.

Skrypt `init-secrets.sh` poprosi w ukrytym polu tylko o hasło aplikacji Gmail i sam wygeneruje pozostałe wartości. Utworzy cztery nieśledzone przez Git pliki:

- `/srv/matma-start/secrets/db_password` — hasło użytkownika aplikacji,
- `/srv/matma-start/secrets/db_root_password` — inne, długie hasło administratora MySQL,
- `/srv/matma-start/secrets/mail_password` — hasło aplikacji Gmail,
- `/srv/matma-start/secrets/monitoring_token` — minimum 32 losowe znaki.

Wartości nie są wyświetlane, przekazywane jako argumenty poleceń ani zapisywane w historii powłoki. Skrypt nie nadpisze istniejących plików, aby przypadkowo nie odciąć aplikacji od już utworzonej bazy. `validate-config.sh` kontroluje kompletność, długości, uprawnienia oraz brak sekretów w `server.env`, nie ujawniając ich treści.

Backend działa bez uprawnień administratora jako `10001:10001`. Bootstrap tworzy na VPS grupę o GID `10001`, a użytkownik `matmastart` zostaje do niej dodany. `db_password`, `mail_password` i `monitoring_token` mają prawa `640` i są czytelne wyłącznie dla właściciela oraz tej grupy. `db_root_password` pozostaje z prawami `600`. Po ponownym uruchomieniu bootstrapu należy zakończyć bieżącą sesję i zalogować się ponownie, aby członkostwo w grupie zaczęło działać.

Workflow GitHub Actions uruchamia dodatkowo `check-tracked-secrets.sh`. Budowa zostanie przerwana, jeśli Git zacznie śledzić prywatny plik `.env`, przypisanie któregoś z wymaganych sekretów albo klucz prywatny.

Serwer musi jednorazowo zalogować się do prywatnych obrazów GitHub Container Registry. Użyj osobnego tokenu GitHub tylko z uprawnieniem `read:packages`:

```bash
sudo -iu matmastart
docker login ghcr.io -u MuniekFrom
```

Wklej token dopiero w bezpiecznym pytaniu programu `docker login`.

## 4. Pierwsze uruchomienie

```bash
sudo -iu matmastart
cd /srv/matma-start
./scripts/deploy.sh PEŁNY_40-ZNAKOWY_SHA_COMMITA
```

Użyj identyfikatora commita, dla którego obrazy zostały już zbudowane w GitHub Actions. Dokładny SHA zapewnia powtarzalne wdrożenie i pozwala wrócić do poprzedniej wersji; tag `latest` pozostaje jedynie awaryjną opcją ręcznego startu.

Stan i logi:

```bash
docker compose --env-file server.env --env-file release.env -f compose.yaml ps
docker compose --env-file server.env --env-file release.env -f compose.yaml logs --tail=100 backend
```

## 5. Automatyczne aktualizacje z GitHuba

W ustawieniach prywatnego repozytorium dodaj sekrety Actions:

- `SERVER_HOST` — IP lub nazwa serwera,
- `SERVER_PORT` — zwykle `22`,
- `SERVER_USER` — `matmastart`,
- `SERVER_SSH_PRIVATE_KEY` — prywatny klucz dedykowany wdrożeniom,
- `SERVER_SSH_KNOWN_HOSTS` — wcześniej zweryfikowany wpis klucza hosta SSH.

Użyj osobnego klucza tylko do wdrożeń. Wygeneruj go lokalnie, dodaj zawartość pliku `.pub` do `/home/matmastart/.ssh/authorized_keys` na serwerze, a klucz prywatny zapisz jako `SERVER_SSH_PRIVATE_KEY`:

```bash
ssh-keygen -t ed25519 -a 100 -N '' -f matmastart_deploy -C github-actions-matmastart
```

Klucz hosta dla `SERVER_SSH_KNOWN_HOSTS` pobierz dopiero po porównaniu jego odcisku z odciskiem wyświetlonym bezpośrednio w konsoli VPS. Nie wyłączaj logowania hasłem ani dostępu administratora, dopóki nie potwierdzisz w drugim terminalu, że nowy klucz działa.

Dodaj zmienną repozytorium `PRODUCTION_DEPLOY_ENABLED=true` dopiero po udanym pierwszym uruchomieniu. Od tej chwili każdy poprawnie przetestowany commit w gałęzi `main`:

1. buduje osobne obrazy frontendu i backendu,
2. zapisuje je w prywatnym GHCR,
3. wykonuje kopię MySQL,
4. uruchamia dokładnie wersję oznaczoną SHA commita,
5. sprawdza bazę, backend, frontend i proxy,
6. sprawdza publiczne adresy HTTPS strony i `/actuator/health`,
7. automatycznie przywraca poprzednią wersję aplikacji po nieudanej kontroli.

## 6. Monitoring zewnętrzny

Workflow `.github/workflows/monitor-production.yml` co 5 minut sprawdza spoza VPS-a stronę główną oraz `https://api.matmastart.pl/actuator/health`. Po wykryciu awarii tworzy tylko jedno otwarte zgłoszenie GitHub przypisane właścicielowi repozytorium. Po odzyskaniu dostępności dopisuje informację o powrocie i zamyka zgłoszenie. Nie używa tokenu monitoringu backendu ani żadnych danych użytkowników.

Po pierwszym uruchomieniu workflow:

1. w GitHub włącz powiadomienia e-mail dla przypisanych zgłoszeń i nieudanych Actions,
2. uruchom ręcznie `Monitor production` z opcją `simulate_failure=true`,
3. potwierdź otrzymanie alertu,
4. uruchom go ponownie bez symulacji i sprawdź automatyczne zamknięcie zgłoszenia.

Harmonogram GitHub nie gwarantuje uruchomienia dokładnie co do sekundy, ale jest niezależny od VPS-a i wystarcza jako bezpłatny monitoring startowy. Jeżeli wymagany będzie alert w czasie do jednej minuty, można później dodać płatny monitor 60-sekundowy bez zmiany aplikacji.

## 7. Kopie i odtworzenie

Kopie są wykonywane przed każdą aktualizacją oraz automatycznie codziennie około 03:15. Trafiają do `/srv/matma-start/backups` i są przechowywane przez 14 dni. Pominięte uruchomienie (np. podczas restartu serwera) zostanie wykonane po jego powrocie. Każdy plik `.sql.gz` ma odpowiadający mu plik `.sha256`.

Skrypt:

- wymaga co najmniej 512 MB wolnego miejsca,
- wykonuje spójny zrzut transakcyjny,
- sprawdza archiwum gzip i zapisuje sumę SHA-256,
- blokuje równoczesny backup, restore albo wdrożenie na maksymalnie 30 minut,
- zgłasza błąd zamiast pozornego sukcesu, jeżeli baza nie działa.

Stan harmonogramu sprawdzisz poleceniem:

```bash
systemctl list-timers matma-start-backup.timer
```

Dodatkową kopię wykonasz poleceniem:

```bash
/srv/matma-start/scripts/backup.sh
```

### Kontrola kopii bez zmiany bazy

Przed odtworzeniem zawsze sprawdź wybraną kopię. Ta operacja nie zatrzymuje aplikacji i nie modyfikuje bazy:

```bash
/srv/matma-start/scripts/restore.sh \
  /srv/matma-start/backups/matmastart-DATA.sql.gz \
  --verify-only
```

### Odtworzenie produkcyjne

Wybierz spokojne okno serwisowe, sprawdź nazwę pliku i dopiero potem wykonaj:

```bash
/srv/matma-start/scripts/restore.sh \
  /srv/matma-start/backups/matmastart-DATA.sql.gz \
  --confirm-restore
```

Procedura automatycznie:

1. sprawdza SHA-256 i integralność gzip,
2. wykonuje nową kopię bieżącego stanu,
3. zatrzymuje backend, aby użytkownicy nie zapisywali danych podczas importu,
4. odtwarza wybraną kopię i uruchamia backend,
5. czeka na poprawny stan `/actuator/health`,
6. w razie błędu przywraca kopię wykonaną w punkcie 2; jeśli również to się nie uda, pozostawia backend zatrzymany i wypisuje komunikat krytyczny.

Po udanej operacji sprawdź logowanie, konto testowe i najważniejsze dane użytkownika. Co najmniej raz na kwartał wykonuj próbne odtworzenie na osobnej bazie testowej.

Kopie na tym samym VPS chronią przed błędem wdrożenia, ale nie przed utratą całego serwera. Skrypty obsługują prywatny magazyn zgodny z S3, a `restic` szyfruje pliki jeszcze przed wysłaniem. Hasło szyfrowania nie trafia do dostawcy magazynu. Nie wysyłaj kopii jako zwykłego załącznika e-mail.

### Prywatny magazyn S3 poza VPS-em

W OVHcloud utwórz w osobnym projekcie Public Cloud prywatny kontener **Standard Object Storage** zgodny z S3. Wybierz region w Europejskim Obszarze Gospodarczym i nie włączaj publicznego dostępu. Utwórz osobnego użytkownika Object Storage mającego dostęp wyłącznie do kontenera z kopiami. Zapisz endpoint S3, region, Access key i Secret key.

Do istniejącego `/srv/matma-start/server.env` dodaj lub zmień:

```dotenv
OFFSITE_BACKUP_ENABLED=true
OFFSITE_BACKUP_REPOSITORY=s3:https://ENDPOINT-S3/NAZWA-PRYWATNEGO-KONTENERA
OFFSITE_BACKUP_REGION=REGION-OVH
OFFSITE_BACKUP_KEEP_DAILY=14
OFFSITE_BACKUP_KEEP_WEEKLY=8
OFFSITE_BACKUP_KEEP_MONTHLY=12
BACKUP_HEARTBEAT_ENABLED=false
```

Nie wpisuj Access key, Secret key, hasła szyfrowania ani URL-a heartbeat do `server.env`. Następnie jako `matmastart` wykonaj:

```bash
cd /srv/matma-start
./scripts/configure-offsite-backup.sh
./scripts/validate-config.sh
./scripts/init-offsite-backup.sh
./scripts/backup.sh
./scripts/verify-offsite-backup.sh
```

`configure-offsite-backup.sh` zapisuje dane dostępu w plikach z prawami `600`. Hasło szyfrowania trzeba zachować również poza VPS-em, najlepiej w menedżerze haseł. Bez niego kopii nie da się odzyskać nawet przy poprawnych kluczach S3.

`verify-offsite-backup.sh` pobiera najnowszą zaszyfrowaną migawkę i odtwarza ją w tymczasowym kontenerze MySQL bez sieci. Produkcyjna baza nie jest zatrzymywana ani modyfikowana, a kontener i wolumen testowy są usuwane po sprawdzeniu.

Opcjonalnie utwórz w zewnętrznym systemie monitoringu heartbeat oczekiwany raz na dobę. Jego prywatny URL zapisz poleceniem `./scripts/configure-backup-heartbeat.sh`, a następnie ustaw `BACKUP_HEARTBEAT_ENABLED=true`. Ping jest wysyłany dopiero po poprawnym utworzeniu i przesłaniu kopii; brak pingu oznacza alert o niedziałającym backupie.

## 8. Testy po wdrożeniu

Po każdym wdrożeniu wykonaj część krytyczną z [checklisty testów](POST_DEPLOY_CHECKLIST.md). Przed pierwszym publicznym uruchomieniem, po odtworzeniu bazy oraz po zmianach bezpieczeństwa wykonaj również pełną kontrolę i zapisz SHA sprawdzanej wersji oraz wynik `GO` albo `NO-GO`.
