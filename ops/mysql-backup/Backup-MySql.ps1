[CmdletBinding()]
param(
    [string]$BackupRoot = 'C:\Backups\MatematykaPodstawowka',
    [string]$DatabaseName = 'matematyka_podstawowka',
    [string]$LoginPath = 'matematyka_backup',
    [int]$RetentionDays = 14,
    [string]$MySqlDumpPath = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

function Resolve-MySqlDump {
    param([string]$PreferredPath)
    if (Test-Path -LiteralPath $PreferredPath -PathType Leaf) {
        return (Resolve-Path -LiteralPath $PreferredPath).Path
    }
    $command = Get-Command 'mysqldump.exe' -ErrorAction SilentlyContinue
    if ($null -ne $command) { return $command.Source }
    throw 'Nie znaleziono mysqldump.exe. Zainstaluj MySQL Client albo podaj parametr -MySqlDumpPath.'
}

if ($DatabaseName -notmatch '^[A-Za-z0-9_]+$') {
    throw 'Nazwa bazy moze zawierac wylacznie litery, cyfry i znak podkreslenia.'
}
if ($RetentionDays -lt 1) { throw 'RetentionDays musi wynosic co najmniej 1.' }

$dumpDirectory = Join-Path $BackupRoot 'dumps'
$logDirectory = Join-Path $BackupRoot 'logs'
New-Item -ItemType Directory -Path $dumpDirectory -Force | Out-Null
New-Item -ItemType Directory -Path $logDirectory -Force | Out-Null

$timestamp = Get-Date -Format 'yyyy-MM-dd_HH-mm-ss'
$baseName = "${DatabaseName}_${timestamp}"
$temporarySql = Join-Path $dumpDirectory "${baseName}.sql.part"
$temporaryGzip = Join-Path $dumpDirectory "${baseName}.sql.gz.part"
$backupFile = Join-Path $dumpDirectory "${baseName}.sql.gz"
$checksumFile = "${backupFile}.sha256"
$logFile = Join-Path $logDirectory ((Get-Date -Format 'yyyy-MM') + '.log')

function Write-BackupLog {
    param([string]$Message)
    $line = '{0} {1}' -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss'), $Message
    Add-Content -LiteralPath $logFile -Value $line -Encoding UTF8
    Write-Output $line
}

try {
    $dumpExecutable = Resolve-MySqlDump -PreferredPath $MySqlDumpPath
    Write-BackupLog "START baza=$DatabaseName"
    $arguments = @(
        "--login-path=$LoginPath", '--host=127.0.0.1', '--port=3306', '--protocol=tcp',
        '--single-transaction', '--quick', '--routines', '--triggers', '--events',
        '--hex-blob', '--no-tablespaces', '--set-gtid-purged=OFF',
        '--default-character-set=utf8mb4', '--databases', $DatabaseName
    )

    $startInfo = New-Object System.Diagnostics.ProcessStartInfo
    $startInfo.FileName = $dumpExecutable
    $startInfo.Arguments = ($arguments -join ' ')
    $startInfo.UseShellExecute = $false
    $startInfo.CreateNoWindow = $true
    $startInfo.RedirectStandardOutput = $true
    $startInfo.RedirectStandardError = $true
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $startInfo
    if (-not $process.Start()) { throw 'Nie udalo sie uruchomic mysqldump.' }

    $sqlStream = [System.IO.File]::Create($temporarySql)
    try {
        $stdoutCopy = $process.StandardOutput.BaseStream.CopyToAsync($sqlStream)
        $stderrRead = $process.StandardError.ReadToEndAsync()
        $process.WaitForExit()
        [void]$stdoutCopy.GetAwaiter().GetResult()
        $errorText = $stderrRead.GetAwaiter().GetResult()
    }
    finally { $sqlStream.Dispose() }

    if ($process.ExitCode -ne 0) {
        throw "mysqldump zakonczyl sie kodem $($process.ExitCode): $errorText"
    }
    $sqlLength = (Get-Item -LiteralPath $temporarySql).Length
    if ($sqlLength -lt 512) { throw "Utworzony eksport jest podejrzanie maly ($sqlLength bajtow)." }

    $sourceStream = [System.IO.File]::OpenRead($temporarySql)
    $targetStream = [System.IO.File]::Create($temporaryGzip)
    $gzipStream = New-Object System.IO.Compression.GZipStream($targetStream, [System.IO.Compression.CompressionMode]::Compress)
    try { $sourceStream.CopyTo($gzipStream) }
    finally {
        $gzipStream.Dispose()
        $targetStream.Dispose()
        $sourceStream.Dispose()
    }

    $checkFile = [System.IO.File]::OpenRead($temporaryGzip)
    $checkGzip = New-Object System.IO.Compression.GZipStream($checkFile, [System.IO.Compression.CompressionMode]::Decompress)
    try {
        $buffer = New-Object byte[] 512
        $bytesRead = $checkGzip.Read($buffer, 0, $buffer.Length)
        if ($bytesRead -lt 128) { throw 'Nie udalo sie potwierdzic poprawnosci skompresowanej kopii.' }
    }
    finally {
        $checkGzip.Dispose()
        $checkFile.Dispose()
    }

    Move-Item -LiteralPath $temporaryGzip -Destination $backupFile
    Remove-Item -LiteralPath $temporarySql -Force
    $hash = (Get-FileHash -LiteralPath $backupFile -Algorithm SHA256).Hash
    Set-Content -LiteralPath $checksumFile -Value "$hash  $([System.IO.Path]::GetFileName($backupFile))" -Encoding ASCII

    $cutoff = (Get-Date).AddDays(-$RetentionDays)
    $expiredBackups = @(Get-ChildItem -LiteralPath $dumpDirectory -File -Filter "${DatabaseName}_*.sql.gz" |
        Where-Object { $_.LastWriteTime -lt $cutoff })
    foreach ($expiredBackup in $expiredBackups) {
        $expiredChecksum = "$($expiredBackup.FullName).sha256"
        Remove-Item -LiteralPath $expiredBackup.FullName -Force
        if (Test-Path -LiteralPath $expiredChecksum) { Remove-Item -LiteralPath $expiredChecksum -Force }
    }
    Get-ChildItem -LiteralPath $logDirectory -File -Filter '*.log' |
        Where-Object { $_.LastWriteTime -lt (Get-Date).AddDays(-90) } | Remove-Item -Force

    $size = (Get-Item -LiteralPath $backupFile).Length
    Write-BackupLog "SUCCESS plik=$backupFile rozmiar=$size usuniete_stare=$($expiredBackups.Count)"
}
catch {
    foreach ($partialFile in @($temporarySql, $temporaryGzip)) {
        if (Test-Path -LiteralPath $partialFile) { Remove-Item -LiteralPath $partialFile -Force }
    }
    Write-BackupLog "ERROR $($_.Exception.Message)"
    Write-Error $_
    exit 1
}
