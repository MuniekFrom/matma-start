[CmdletBinding()]
param(
    [string]$TaskName = 'MatematykaPodstawowka-MySQL-Backup',
    [string]$DailyAt = '03:00'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
if ($DailyAt -notmatch '^([01]\d|2[0-3]):[0-5]\d$') { throw 'Godzina musi miec format HH:mm, np. 03:00.' }

$backupScript = Join-Path $PSScriptRoot 'Backup-MySql.ps1'
if (-not (Test-Path -LiteralPath $backupScript -PathType Leaf)) { throw "Nie znaleziono skryptu kopii: $backupScript" }
$powershell = "$env:SystemRoot\System32\WindowsPowerShell\v1.0\powershell.exe"
$time = [DateTime]::Today.Add([TimeSpan]::ParseExact($DailyAt, 'hh\:mm', $null))
$arguments = "-NoProfile -NonInteractive -ExecutionPolicy Bypass -File `"$backupScript`""
$action = New-ScheduledTaskAction -Execute $powershell -Argument $arguments
$trigger = New-ScheduledTaskTrigger -Daily -At $time
$settings = New-ScheduledTaskSettingsSet -StartWhenAvailable -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -ExecutionTimeLimit (New-TimeSpan -Hours 1)
$currentUser = [System.Security.Principal.WindowsIdentity]::GetCurrent().Name
$principal = New-ScheduledTaskPrincipal -UserId $currentUser -LogonType Interactive -RunLevel Limited

Register-ScheduledTask -TaskName $TaskName -Action $action -Trigger $trigger -Settings $settings -Principal $principal `
    -Description 'Codzienna kopia bazy MySQL aplikacji Matematyka Podstawowka.' -Force | Out-Null
$taskInfo = Get-ScheduledTaskInfo -TaskName $TaskName
Write-Host "Zadanie '$TaskName' zostalo zapisane." -ForegroundColor Green
Write-Host "Nastepne uruchomienie: $($taskInfo.NextRunTime)"
