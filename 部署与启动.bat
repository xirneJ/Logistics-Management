@echo off
chcp 65001 >nul
echo ============================================
echo   1) Build frontend + jar
echo   2) Start MySQL + application
echo ============================================
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0deploy\scripts\build-all.ps1"
if errorlevel 1 (
  echo.
  echo BUILD FAILED - see messages above
  pause
  exit /b 1
)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0deploy\scripts\start-all.ps1"
if errorlevel 1 (
  echo.
  echo START FAILED - see messages above
  pause
  exit /b 1
)
echo.
echo Done. Browser should be open.
pause
