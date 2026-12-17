@echo off
setlocal
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\init-demo.ps1"
exit /b %ERRORLEVEL%
