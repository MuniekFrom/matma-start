[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)] [string]$BackupFile,
    [switch]$ConfirmRestore,
    [string]$LoginPath = 'matematyka_backup',
    [string]$MySqlPath = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
if (-not $ConfirmRestore) { throw 'Odtwarzanie zmienia dane bazy. Uruchom ponownie z parametrem -ConfirmRestore.' }
if (-not (Test-Path -LiteralPath $BackupFile -PathType Leaf)) { throw "Nie znaleziono kopii: $BackupFile" }
if (-not (Test-Path -LiteralPath $MySqlPath -PathType Leaf)) { throw "Nie znaleziono klienta MySQL: $MySqlPath" }

$checksumFile = "${BackupFile}.sha256"
if (Test-Path -LiteralPath $checksumFile -PathType Leaf) {
    $expectedHash = ((Get-Content -LiteralPath $checksumFile -Raw).Trim() -split '\s+')[0]
    $actualHash = (Get-FileHash -LiteralPath $BackupFile -Algorithm SHA256).Hash
    if ($expectedHash -ne $actualHash) { throw 'Suma SHA-256 kopii jest niepoprawna. Plik mogl zostac uszkodzony.' }
}

$temporarySql = Join-Path ([System.IO.Path]::GetTempPath()) ("matematyka_restore_{0}.sql" -f [Guid]::NewGuid())
try {
    $sourceStream = [System.IO.File]::OpenRead((Resolve-Path -LiteralPath $BackupFile).Path)
    $gzipStream = New-Object System.IO.Compression.GZipStream($sourceStream, [System.IO.Compression.CompressionMode]::Decompress)
    $sqlStream = [System.IO.File]::Create($temporarySql)
    try { $gzipStream.CopyTo($sqlStream) }
    finally {
        $sqlStream.Dispose()
        $gzipStream.Dispose()
        $sourceStream.Dispose()
    }

    $startInfo = New-Object System.Diagnostics.ProcessStartInfo
    $startInfo.FileName = $MySqlPath
    $startInfo.Arguments = "--login-path=$LoginPath --default-character-set=utf8mb4"
    $startInfo.UseShellExecute = $false
    $startInfo.CreateNoWindow = $true
    $startInfo.RedirectStandardInput = $true
    $startInfo.RedirectStandardError = $true
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $startInfo
    if (-not $process.Start()) { throw 'Nie udalo sie uruchomic klienta MySQL.' }

    $stderrRead = $process.StandardError.ReadToEndAsync()
    $inputFile = [System.IO.File]::OpenRead($temporarySql)
    try {
        $inputFile.CopyTo($process.StandardInput.BaseStream)
        $process.StandardInput.Close()
        $process.WaitForExit()
        $errorText = $stderrRead.GetAwaiter().GetResult()
    }
    finally { $inputFile.Dispose() }

    if ($process.ExitCode -ne 0) { throw "Odtwarzanie zakonczylo sie kodem $($process.ExitCode): $errorText" }
    Write-Host 'Kopia zostala poprawnie odtworzona.' -ForegroundColor Green
}
finally {
    if (Test-Path -LiteralPath $temporarySql) { Remove-Item -LiteralPath $temporarySql -Force }
}
