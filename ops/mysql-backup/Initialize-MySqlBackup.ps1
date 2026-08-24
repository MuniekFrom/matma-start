[CmdletBinding()]
param(
    [string]$LoginPath = 'matematyka_backup',
    [string]$HostName = '127.0.0.1',
    [int]$Port = 3306,
    [string]$UserName = 'matematykaapp',
    [string]$MySqlBinDirectory = 'C:\Program Files\MySQL\MySQL Server 8.0\bin'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$configEditor = Join-Path $MySqlBinDirectory 'mysql_config_editor.exe'
$mysql = Join-Path $MySqlBinDirectory 'mysql.exe'
if (-not (Test-Path -LiteralPath $configEditor -PathType Leaf)) { throw "Nie znaleziono mysql_config_editor.exe w $MySqlBinDirectory." }
if (-not (Test-Path -LiteralPath $mysql -PathType Leaf)) { throw "Nie znaleziono mysql.exe w $MySqlBinDirectory." }

Write-Host 'Za chwile MySQL poprosi o haslo uzytkownika bazy.' -ForegroundColor Cyan
Write-Host 'Haslo nie bedzie zapisane w projekcie ani pokazane na ekranie.' -ForegroundColor Cyan
& $configEditor set "--login-path=$LoginPath" "--host=$HostName" "--port=$Port" "--user=$UserName" --password
if ($LASTEXITCODE -ne 0) { throw 'Nie udalo sie zapisac bezpiecznego profilu MySQL.' }

$result = & $mysql "--login-path=$LoginPath" --batch --skip-column-names --execute='SELECT 1;'
if ($LASTEXITCODE -ne 0 -or ($result | Select-Object -First 1) -ne '1') {
    throw 'Profil zostal zapisany, ale test polaczenia z MySQL nie powiodl sie.'
}
Write-Host "Profil '$LoginPath' zostal zapisany i polaczenie dziala." -ForegroundColor Green
