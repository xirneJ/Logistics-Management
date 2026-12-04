# MySQL 恢复脚本
param(
    [Parameter(Mandatory = $true)][string]$BackupFile,
    [string]$MysqlBin = $env:MYSQL_BIN,
    [string]$User = $(if ($env:DB_USER) { $env:DB_USER } else { 'root' }),
    [string]$Password = $env:DB_PASSWORD,
    [string]$Database = $(if ($env:DB_NAME) { $env:DB_NAME } else { 'logistics_platform' })
)

$ErrorActionPreference = 'Stop'
if (-not (Test-Path $BackupFile)) {
    Write-Host "Backup file not found: $BackupFile" -ForegroundColor Red
    exit 1
}
if ([string]::IsNullOrWhiteSpace($MysqlBin) -or -not (Test-Path (Join-Path $MysqlBin 'mysql.exe'))) {
    Write-Host 'MYSQL_BIN is required and must point to the MySQL bin directory.' -ForegroundColor Red
    exit 1
}
if ([string]::IsNullOrWhiteSpace($Password)) {
    Write-Host 'DB_PASSWORD is required. Set it in the environment instead of hard-coding it.' -ForegroundColor Red
    exit 1
}

Write-Host "Restoring $BackupFile -> $Database" -ForegroundColor Yellow
$previousPassword = $env:MYSQL_PWD
try {
    $env:MYSQL_PWD = $Password
    & (Join-Path $MysqlBin 'mysql.exe') -u$User --default-character-set=utf8mb4 "$Database" -e "source $($BackupFile -replace '\\','/')"
} finally {
    if ($null -eq $previousPassword) { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
    else { $env:MYSQL_PWD = $previousPassword }
}

if ($LASTEXITCODE -eq 0) {
    Write-Host 'Restore OK' -ForegroundColor Green
} else {
    Write-Host 'Restore FAILED' -ForegroundColor Red
    exit 1
}
