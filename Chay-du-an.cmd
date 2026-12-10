@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0warehouse\run-local.ps1"
if errorlevel 1 (
    echo.
    echo Startup failed. Read the error above before closing this window.
    pause
)
endlocal
