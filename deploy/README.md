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
sudo chown -R matmastart:matmastart /srv/matma-start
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

## 6. Kopie i odtworzenie

Kopie przed aktualizacją oraz automatyczne kopie wykonywane codziennie około 03:15 trafiają do `/srv/matma-start/backups` i są przechowywane przez 14 dni. Pominięte uruchomienie (np. podczas restartu serwera) zostanie wykonane po jego powrocie. Stan harmonogramu sprawdzisz poleceniem:

```bash
systemctl list-timers matma-start-backup.timer
```

Dodatkową kopię wykonasz poleceniem:

```bash
/srv/matma-start/scripts/backup.sh
```

Odtworzenie jest celowo chronione dodatkowym argumentem:

```bash
/srv/matma-start/scripts/restore.sh /srv/matma-start/backups/nazwa-kopii.sql.gz --confirm-restore
```
