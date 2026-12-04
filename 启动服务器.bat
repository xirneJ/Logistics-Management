@echo off
chcp 65001 >nul
echo ============================================
echo   Logistics Platform - start services
echo   (MySQL + Backend, UI served on :8080)
echo ============================================
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0deploy\scripts\start-all.ps1"
if errorlevel 1 (
  echo.
  echo START FAILED - see messages above
  pause
  exit /b 1
)
echo.
pause
