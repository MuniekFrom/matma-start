# Monitoring Matma Start

Backend udostępnia publiczne `GET /actuator/health` oraz chronione metryki
`GET /actuator/prometheus`. Metryki wymagają nagłówka
`Authorization: Bearer <MONITORING_TOKEN>`.

## Uruchomienie na serwerze

1. Wygeneruj co najmniej 32-znakowy losowy `MONITORING_TOKEN` i ustaw tę samą
   wartość w środowisku backendu oraz w pliku dostępnym tylko dla Prometheusa:
   `/etc/prometheus/secrets/backend-monitoring-token`.
2. Ustaw uprawnienia pliku sekretu tak, aby odczytywał go wyłącznie proces
   Prometheusa. Nie dodawaj tego pliku do repozytorium.
3. Jeżeli backend nie jest dostępny jako `backend:8080`, zmień `targets` w
   `prometheus.yml` na wewnętrzny adres usługi. Nie wystawiaj portu Prometheusa
   ani Alertmanagera publicznie.
4. Skopiuj `alertmanager.yml.example` poza repozytorium jako
   `alertmanager.yml`, uzupełnij adresy i hasło SMTP z menedżera sekretów.
5. Zamontuj `prometheus.yml`, `alerts.yml` i prywatny `alertmanager.yml` w
   odpowiednich usługach Prometheus/Alertmanager.

Reguły wysyłają alert, gdy backend jest niedostępny przez 2 minuty, wystąpi
błąd poczty lub w 5 minut pojawi się co najmniej 20 nieudanych/zablokowanych
prób uwierzytelnienia. Progi można zmienić w `alerts.yml` po obserwacji
rzeczywistego ruchu.

## Kontrola

Przykładowy odczyt metryk (nie wpisuj sekretu do historii współdzielonego
terminala):

```powershell
$headers = @{ Authorization = "Bearer $env:MONITORING_TOKEN" }
Invoke-WebRequest http://localhost:8080/actuator/prometheus -Headers $headers
```

Samo monitorowanie wewnętrzne nie wykryje wszystkich awarii DNS, certyfikatu
HTTPS ani reverse proxy. Po publikacji warto dodatkowo skierować zewnętrzny
monitor dostępności na `https://api.matmastart.pl/actuator/health`.

## Zasady bezpiecznych logów

Zdarzenia `security.audit` zawierają wyłącznie ustalone pola, np.
`event`, `outcome`, `method`, `message_type` i bezpieczną nazwę klasy błędu.
Nie zapisują adresów e-mail, nicków, IP, treści wiadomości, haseł, kodów ani
tokenów. Wyjątki SMTP nie są logowane z treścią ani stosem, ponieważ odpowiedź
serwera pocztowego może zawierać dane odbiorcy.
