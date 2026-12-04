# Start MySQL + Spring Boot (serves UI + API on 8080). Idempotent, fail-fast.
# ASCII-only output. Exit code != 0 means startup failed.
param(
    [switch]$NoBrowser
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..\..").Path
$envDir = if ($env:LOGISTICS_ENV_DIR) { $env:LOGISTICS_ENV_DIR } else { 'D:\logistics-env' }
$mysqld = "$envDir\mysql\mysql-8.0.27-winx64\bin\mysqld.exe"
$myini = "$envDir\my.ini"
$java = "$envDir\jdk\jdk-17.0.21.1+2\bin\java.exe"
$jar = Join-Path $root 'backend\target\logistics-backend-1.0.0.jar'
$outLog = "$envDir\app.log"
$errLog = "$envDir\app.err.log"
$healthUrl = 'http://127.0.0.1:8080/api/v1/health'

function Test-Port([int]$port) {
    return [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)
}
function Test-Health {
    try {
        $r = Invoke-WebRequest $healthUrl -UseBasicParsing -TimeoutSec 5
        return $r.StatusCode -eq 200
    } catch { return $false }
}

Write-Host '[1/2] MySQL (3306)' -ForegroundColor Cyan
if (-not (Test-Port 3306)) {
    if (-not (Test-Path $mysqld)) { Write-Host '  mysqld.exe not found' -ForegroundColor Red; exit 1 }
    Start-Process -FilePath $mysqld -ArgumentList "--defaults-file=`"$myini`"" -WindowStyle Hidden
    for ($i = 0; $i -lt 40; $i++) { Start-Sleep -Seconds 1; if (Test-Port 3306) { break } }
}
if (-not (Test-Port 3306)) {
    Write-Host "  MySQL failed to start, see $envDir\mysql-error.log" -ForegroundColor Red
    exit 1
}
Write-Host '  MySQL OK' -ForegroundColor Green

if ([string]::IsNullOrWhiteSpace($env:DB_PASSWORD)) {
    Write-Host 'DB_PASSWORD is required for the local launcher.' -ForegroundColor Red
    Write-Host 'Set it first, for example:  $env:DB_PASSWORD = ''your-password''' -ForegroundColor Yellow
    exit 1
}
if ([string]::IsNullOrWhiteSpace($env:JWT_SECRET)) {
    $bytes = New-Object byte[] 48
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
    Write-Host '  JWT_SECRET not set; generated an ephemeral development secret.' -ForegroundColor Yellow
}

Write-Host '[2/2] Application (8080, UI + API)' -ForegroundColor Cyan
if (Test-Port 8080) {
    if (Test-Health) {
        Write-Host '  already running and healthy, reuse' -ForegroundColor Green
    } else {
        Write-Host '  port 8080 occupied but health check failed' -ForegroundColor Yellow
        Write-Host '  stop the old process first:  Get-NetTCPConnection -LocalPort 8080 | % { Stop-Process -Id $_.OwningProcess -Force }' -ForegroundColor Yellow
        exit 1
    }
} else {
    if (-not (Test-Path $jar)) {
        Write-Host '  jar missing. Build first: deploy\scripts\build-all.ps1' -ForegroundColor Red
        exit 1
    }
    if (-not (Test-Path $java)) {
        Write-Host "  java not found: $java" -ForegroundColor Red
        exit 1
    }
    Start-Process -FilePath $java `
        -ArgumentList @('-Xms256m', '-Xmx768m', '-Dfile.encoding=UTF-8', '-jar', "`"$jar`"") `
        -WorkingDirectory (Join-Path $root 'backend') -WindowStyle Hidden `
        -RedirectStandardOutput $outLog -RedirectStandardError $errLog

    $ok = $false
    for ($i = 0; $i -lt 60; $i++) {
        Start-Sleep -Seconds 1
        if (Test-Health) { $ok = $true; break }
    }
    if (-not $ok) {
        Write-Host '  application failed to become healthy in 60s' -ForegroundColor Red
        if (Test-Path $errLog) { Get-Content $errLog -Tail 15 }
        exit 1
    }
    Write-Host '  application OK (health 200)' -ForegroundColor Green
}

$url = 'http://localhost:8080/#/login'
Write-Host ''
Write-Host "Local : $url" -ForegroundColor Cyan
Write-Host 'LAN   : http://<this-machine-ip>:8080/#/login' -ForegroundColor Cyan
Write-Host 'Accounts: admin/123456  user/123456  courier01/123456' -ForegroundColor Gray
if (-not $NoBrowser) { Start-Process $url }
exit 0
