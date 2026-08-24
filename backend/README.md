# MatematykaPodstawowka — backend MVP

Backend REST dla platformy edukacyjnej z matematyką dla klas 1–8.

## Uruchomienie

W IntelliJ uruchom klasę `MatematykaPodstawowkaApplication` albo wykonaj:

```powershell
.\mvnw.cmd spring-boot:run
```

Serwer będzie dostępny pod adresem `http://localhost:8080`.

## Testy

```powershell
.\mvnw.cmd test
```

## Podstawowe endpointy

| Metoda | Adres | Zastosowanie |
| --- | --- | --- |
| GET | `/api/grades` | Lista klas 1–8 |
| GET | `/api/grades/{gradeNumber}/topics` | Działy wybranej klasy |
| GET | `/api/topics/{topicId}` | Informacje o dziale |
| GET | `/api/topics/{topicId}/lessons` | Lekcje w dziale |
| GET | `/api/lessons/{lessonId}` | Pełna treść lekcji |
| GET | `/api/topics/{topicId}/exercises` | Zadania bez poprawnych odpowiedzi |
| POST | `/api/exercises/{exerciseId}/check` | Sprawdzenie odpowiedzi ucznia |

Przykładowe żądania gotowe do uruchomienia w IntelliJ Ultimate znajdują się w pliku `api.http`.

## Dane

Aktualna wersja przechowuje przykładowe treści w pamięci aplikacji: po jednym dziale, jednej lekcji i dwóch zadaniach dla każdej klasy. Następny etap może zastąpić ten katalog bazą MySQL z migracjami Flyway bez zmiany adresów API używanych przez frontend.
