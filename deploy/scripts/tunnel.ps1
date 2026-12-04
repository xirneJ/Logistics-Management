# 公网隧道：把 8080（前端 + 接口同端口）映射成 https 公网地址
# 使用 Cloudflare 快速隧道（无需注册账号）
# 用法：先下载 cloudflared.exe 到 deploy/tools/，再双击 启动公网隧道.bat
$ErrorActionPreference = 'SilentlyContinue'
$root = (Resolve-Path "$PSScriptRoot\..\..").Path
$cf = Join-Path $root 'deploy\tools\cloudflared.exe'
$log = Join-Path $env:TEMP 'logistics-cf.log'
$urlFile = Join-Path $root 'deploy\当前公网地址.txt'

function Test-Port([int]$port) {
    return [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)
}

if (-not (Test-Port 8080)) {
    Write-Host '后端未启动，请先运行 启动服务器.bat' -ForegroundColor Yellow
    exit 1
}
if (-not (Test-Path $cf)) {
    Write-Host "缺少 cloudflared：$cf" -ForegroundColor Red
    Write-Host '请从 https://github.com/cloudflare/cloudflared/releases 下载 Windows amd64 版本。' -ForegroundColor Yellow
    exit 1
}

Get-Process cloudflared -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 1

Start-Process -FilePath 'cmd.exe' `
    -ArgumentList "/c `"$cf`" tunnel --url http://127.0.0.1:8080 --no-autoupdate --protocol http2 > `"$log`" 2>&1" `
    -WindowStyle Hidden

Write-Host '正在建立 Cloudflare 隧道...' -ForegroundColor Cyan
$url = $null
for ($i = 0; $i -lt 30; $i++) {
    Start-Sleep -Seconds 2
    if (Test-Path $log) {
        $m = Select-String -Path $log -Pattern 'https://[a-z0-9-]+\.trycloudflare\.com' -AllMatches
        if ($m) { $url = $m.Matches[0].Value; break }
    }
}

if (-not $url) {
    Write-Host '隧道建立失败：请检查网络（需能访问 *.trycloudflare.com 与 Cloudflare 边缘节点）' -ForegroundColor Red
    exit 1
}

$full = "$url/#/login"
Set-Content -Path $urlFile -Value $full -Encoding UTF8
Set-Clipboard -Value $full

Write-Host ''
Write-Host '公网地址（已复制到剪贴板）:' -ForegroundColor Green
Write-Host "  $full" -ForegroundColor Cyan
Write-Host ''
Write-Host '演示账号: admin / 123456' -ForegroundColor Gray
Write-Host '注意: 电脑关机/休眠/断网后地址失效；重新运行本脚本会生成新地址。' -ForegroundColor Yellow
