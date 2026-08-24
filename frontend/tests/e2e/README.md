# Testy pełnych ścieżek ucznia

Testy Playwright uruchamiają automatycznie testowy backend Spring Boot oraz frontend vinext.
Nie trzeba wcześniej włączać konfiguracji „Cała aplikacja”.

## Uruchomienie

W terminalu, w katalogu `frontend`:

```powershell
npm.cmd run test:e2e
```

Pierwszy scenariusz sprawdza rejestrację, wybór klasy, lekcję, ćwiczenia, punkty,
złoty medal i wylogowanie. Drugi sprawdza zapis błędu, Zeszyt błędów,
poprawienie podobnego zadania oraz bezpieczne przyznanie punktów przez backend.

## Bezpieczeństwo danych

Backend działa na profilu `e2e`, porcie `18080` i osobnej bazie H2 w pamięci.
Frontend testowy działa na porcie `15173`. Po zakończeniu testów oba procesy są
zatrzymywane, a dane testowe znikają. Testy nie łączą się z lokalnym MySQL.

Przy błędzie Playwright zapisuje zrzut ekranu, nagranie oraz trace w katalogu
`test-results`. Raport HTML trafia do `playwright-report`.
