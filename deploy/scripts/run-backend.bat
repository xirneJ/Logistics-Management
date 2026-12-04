@echo off
setlocal
set "ROOT=%~dp0..\.."
set "ENV_DIR=%LOGISTICS_ENV_DIR%"
if not defined ENV_DIR set "ENV_DIR=D:\logistics-env"
cd /d "%ROOT%\backend"
"%ENV_DIR%\jdk\jdk-17.0.21.1+2\bin\java.exe" -Xms256m -Xmx768m -jar "%ROOT%\backend\target\logistics-backend-1.0.0.jar" > "%ENV_DIR%\app.log" 2>&1
