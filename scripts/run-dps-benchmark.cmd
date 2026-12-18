@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0run-dps-benchmark.ps1" %*
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" (
    echo.
    echo DPS benchmark script failed with exit code %RC%.
    if not defined KOTS_NO_PAUSE pause
)
exit /b %RC%
