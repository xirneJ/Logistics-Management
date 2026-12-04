# MySQL 备份脚本（Windows 本地/局域网主机）
param(
    [string]$MysqlBin = $env:MYSQL_BIN,
    [string]$User = $(if ($env:DB_USER) { $env:DB_USER } else { 'root' }),
    [string]$Password = $env:DB_PASSWORD,
    [string]$Database = $(if ($env:DB_NAME) { $env:DB_NAME } else { 'logistics_platform' }),
    [string]$BackupDir = $(if ($env:LOGISTICS_BACKUP_DIR) { $env:LOGISTICS_BACKUP_DIR } else { Join-Path $env:USERPROFILE 'logistics-backup' })
)

$ErrorActionPreference = 'Stop'
if ([string]::IsNullOrWhiteSpace($MysqlBin) -or -not (Test-Path (Join-Path $MysqlBin 'mysqldump.exe'))) {
    Write-Host 'MYSQL_BIN is required and must point to the MySQL bin directory.' -ForegroundColor Red
    exit 1
}
if ([string]::IsNullOrWhiteSpace($Password)) {
    Write-Host 'DB_PASSWORD is required. Set it in the environment instead of hard-coding it.' -ForegroundColor Red
    exit 1
}

New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$file = Join-Path $BackupDir "$Database-$stamp.sql"
$previousPassword = $env:MYSQL_PWD

try {
    $env:MYSQL_PWD = $Password
    & (Join-Path $MysqlBin 'mysqldump.exe') -u$User --default-character-set=utf8mb4 `
        --single-transaction --routines --triggers $Database | Out-File -FilePath $file -Encoding utf8
} finally {
    if ($null -eq $previousPassword) { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
    else { $env:MYSQL_PWD = $previousPassword }
}

if ($LASTEXITCODE -ne 0 -or -not (Test-Path $file)) {
    Write-Host 'Backup FAILED' -ForegroundColor Red
    exit 1
}

$size = [math]::Round((Get-Item $file).Length / 1KB, 1)
Write-Host "Backup OK: $file ($size KB)" -ForegroundColor Green

# 仅保留最近 14 份
Get-ChildItem $BackupDir -Filter "$Database-*.sql" |
    Sort-Object LastWriteTime -Descending |
    Select-Object -Skip 14 |
    Remove-Item -Force
