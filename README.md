# Matma Start

Bezpłatna platforma do nauki matematyki dla uczniów klas 1–8.

Projekt składa się z:

- `frontend/` — aplikacja internetowa,
- `backend/` — API Spring Boot,
- `ops/` — przykładowa konfiguracja monitoringu i kopii zapasowych.

## Uruchomienie lokalne

1. Skopiuj pliki `.env.example` do lokalnych plików `.env` we frontendzie i backendzie.
2. Uzupełnij lokalne dane bazy i poczty. Pliki `.env` nie są zapisywane w Git.
3. Uruchom backend z katalogu `backend/`.
4. Uruchom frontend z katalogu `frontend/` poleceniem `npm run dev`.

Frontend lokalnie korzysta z portu `3000`, a backend z portu `8080`.

## Testy

- backend: `mvnw.cmd test`
- frontend: `npm test`
- kontrola stylu frontendu: `npm run lint`

## Produkcja

Wdrożenie wymaga profilu Spring `production`, zewnętrznych sekretów, szyfrowanego połączenia z MySQL, HTTPS oraz ustawionych adresów frontendu i API. Nie zapisuj haseł ani tokenów w repozytorium.

Gotowa konfiguracja Ubuntu, Docker Compose, automatycznego HTTPS, kopii bazy, rollbacku i aktualizacji z GitHuba znajduje się w `deploy/README.md`.
