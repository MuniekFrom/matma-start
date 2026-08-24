# Kopie bazy MySQL

Kopie są zapisywane w `C:\Backups\MatematykaPodstawowka\dumps` jako pliki
`matematyka_podstawowka_RRRR-MM-DD_GG-mm-ss.sql.gz`. Obok każdej kopii znajduje
się suma kontrolna SHA-256, a przebieg operacji trafia do folderu `logs`.

## Pierwsze uruchomienie

```powershell
cd C:\Java\MatematykaPodstawowka\ops\mysql-backup
.\Initialize-MySqlBackup.ps1
.\Backup-MySql.ps1
.\Install-BackupSchedule.ps1
```

Pierwszy skrypt poprosi o hasło użytkownika `matematykaapp`. Hasło jest
przechowywane przez narzędzie MySQL poza repozytorium i nie znajduje się w
żadnym z tych skryptów.

Harmonogram wykonuje kopię codziennie o 03:00. Jeżeli komputer jest wtedy
wyłączony, zadanie zostanie wykonane po jego ponownym uruchomieniu i zalogowaniu
użytkownika. Domyślnie przechowywane są kopie z ostatnich 14 dni.

## Ręczna kopia

```powershell
.\Backup-MySql.ps1
```

## Odtworzenie

Odtwarzanie zmienia zawartość bazy, dlatego wymaga jawnego potwierdzenia:

```powershell
.\Restore-MySqlBackup.ps1 `
  -BackupFile 'C:\Backups\MatematykaPodstawowka\dumps\NAZWA_KOPII.sql.gz' `
  -ConfirmRestore
```

Przed odtworzeniem produkcyjnej bazy należy zatrzymać backend i wykonać jeszcze
jedną aktualną kopię bezpieczeństwa.
