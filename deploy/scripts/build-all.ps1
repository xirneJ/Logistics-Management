# Unified full-stack build: frontend -> static -> jar
# ASCII-only output to avoid console encoding issues.
param(
    [switch]$SkipTests,
    [switch]$SkipInstall
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..\..").Path
$backend = Join-Path $root 'backend'
$staticDir = Join-Path $backend 'src\main\resources\static'
$distDir = Join-Path $root 'dist'
$jar = Join-Path $backend 'target\logistics-backend-1.0.0.jar'

$envDir = if ($env:LOGISTICS_ENV_DIR) { $env:LOGISTICS_ENV_DIR } else { 'D:\logistics-env' }
$javaHome = "$envDir\jdk\jdk-17.0.21.1+2"
$mvn = "$envDir\mvn\apache-maven-3.9.16\bin\mvn.cmd"
$settings = "$envDir\settings.xml"
if (-not (Test-Path $mvn)) { $mvn = 'mvn' }

if (Test-Path $javaHome) { $env:JAVA_HOME = $javaHome }

function Step($n, $msg) { Write-Host "[$n] $msg" -ForegroundColor Cyan }
function Fail($msg) { Write-Host "[FAIL] $msg" -ForegroundColor Red; exit 1 }

# ---------- 1. frontend deps ----------
Set-Location $root
$lockFile = Join-Path $root 'package-lock.json'
$nodeModules = Join-Path $root 'node_modules'
$stampFile = Join-Path $nodeModules '.lock-hash'
$currentHash = if (Test-Path $lockFile) { (Get-FileHash $lockFile -Algorithm SHA256).Hash } else { '' }
$installedHash = if (Test-Path $stampFile) { (Get-Content $stampFile -Raw).Trim() } else { '' }

if ($SkipInstall) {
    Step 1 'skip dependency install'
} elseif ((Test-Path $nodeModules) -and $currentHash -and ($currentHash -eq $installedHash)) {
    Step 1 'dependencies up to date (package-lock unchanged), skip install'
} else {
    Step 1 'install frontend dependencies (npm ci -> fallback npm install)'
    & npm ci --no-audit --no-fund
    if ($LASTEXITCODE -ne 0) {
        Write-Host '   npm ci unavailable in this environment, falling back to npm install' -ForegroundColor Yellow
        & npm install --no-audit --no-fund
        if ($LASTEXITCODE -ne 0) { Fail 'npm install failed' }
    }
    if ($currentHash) { Set-Content -Path $stampFile -Value $currentHash -Encoding ASCII }
}

# ---------- 2. typecheck ----------
Step 2 'npm run typecheck'
& npm run typecheck
if ($LASTEXITCODE -ne 0) { Fail 'typecheck failed' }

# ---------- 3. build ----------
Step 3 'npm run build'
# 先由脚本清空产物目录（vite 已配置 emptyOutDir=false）
if (Test-Path $distDir) { Remove-Item $distDir -Recurse -Force }
& npm run build
if ($LASTEXITCODE -ne 0) { Fail 'vite build failed' }
if (-not (Test-Path (Join-Path $distDir 'index.html'))) { Fail 'dist/index.html missing' }

# ---------- 4. sync dist into backend static ----------
Step 4 'sync dist -> backend/src/main/resources/static'
if (Test-Path $staticDir) { Remove-Item $staticDir -Recurse -Force }
New-Item -ItemType Directory -Force -Path $staticDir | Out-Null
Copy-Item (Join-Path $distDir '*') $staticDir -Recurse -Force
$indexInStatic = Join-Path $staticDir 'index.html'
if (-not (Test-Path $indexInStatic)) { Fail 'static/index.html missing after copy' }
Write-Host ('   static files: ' + (Get-ChildItem $staticDir -Recurse -File | Measure-Object).Count) -ForegroundColor DarkGray

# ---------- 5. maven package ----------
Step 5 'mvn clean package'
Set-Location $backend
$mvnArgs = @('-B', '-q', '-DskipTests', 'clean', 'package')
if (Test-Path $settings) { $mvnArgs = @('-B', '-q', '-s', $settings) + $mvnArgs }
& $mvn @mvnArgs
if ($LASTEXITCODE -ne 0) { Fail 'maven package failed' }
if (-not (Test-Path $jar)) { Fail 'jar not produced' }

# ---------- 6. verify jar contains latest frontend ----------
Step 6 'verify jar contains static/index.html'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::OpenRead($jar)
try {
    $entry = $zip.Entries | Where-Object { $_.FullName -eq 'BOOT-INF/classes/static/index.html' }
    if (-not $entry) { Fail 'jar does not contain static/index.html' }
    Write-Host ('   jar static/index.html size: ' + $entry.Length + ' bytes') -ForegroundColor DarkGray
} finally { $zip.Dispose() }

$sizeMb = [math]::Round((Get-Item $jar).Length / 1MB, 1)
Write-Host ''
Write-Host "BUILD OK -> $jar ($sizeMb MB)" -ForegroundColor Green
Write-Host 'Next: run deploy/scripts/start-all.ps1 (or 启动服务器.bat)' -ForegroundColor Gray
