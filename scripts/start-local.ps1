# Start backend with credentials loaded from project-root .env
# Usage: powershell -ExecutionPolicy Bypass -File scripts/start-local.ps1
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root ".env"
if (-not (Test-Path $envFile)) {
    Write-Host "[ERROR] .env not found. Copy .env.example to .env and fill DB_PASSWORD." -ForegroundColor Red
    exit 1
}
Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
        $idx = $line.IndexOf("=")
        $key = $line.Substring(0, $idx).Trim()
        $val = $line.Substring($idx + 1).Trim()
        [Environment]::SetEnvironmentVariable($key, $val, "Process")
    }
}
Write-Host "DB_USERNAME=$env:DB_USERNAME  DB_PASSWORD=***" -ForegroundColor Cyan

# JWT secret: read from .env; if missing, generate a temporary one for this run only
if (-not $env:JWT_SECRET) {
    $bytes = New-Object byte[] 32
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
    Write-Host "[WARN] JWT_SECRET not found in .env; generated a temporary key for this run." -ForegroundColor Yellow
}
if (-not $env:JWT_EXPIRES_SECONDS) { $env:JWT_EXPIRES_SECONDS = "7200" }
Write-Host "JWT_SECRET=***(len=$($env:JWT_SECRET.Length))  JWT_EXPIRES_SECONDS=$env:JWT_EXPIRES_SECONDS" -ForegroundColor Cyan

$backend = Join-Path $root "backend"
if (Test-Path (Join-Path $backend "pom.xml")) { $workdir = $backend } else { $workdir = $root }

$mvn = "D:\IntelliJ IDEA 2026.2.2\plugins\maven-plugin\lib\maven3\bin\mvn.cmd"
if (-not (Test-Path $mvn)) { $mvn = "mvn" }
Set-Location $workdir
Write-Host "workdir=$workdir" -ForegroundColor Cyan
& $mvn -q spring-boot:run
