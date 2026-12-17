@echo off
setlocal
cd /d "%~dp0"

call "%~dp0build.bat"
if errorlevel 1 exit /b %ERRORLEVEL%

set "URL=http://127.0.0.1:8080/"
set "DATA_DIR=%~dp0data"
if defined SMARTSTUDYPLANNER_DATA_DIR set "DATA_DIR=%SMARTSTUDYPLANNER_DATA_DIR%"
set "WEB_DIR=%~dp0web"

powershell -NoProfile -ExecutionPolicy Bypass -Command "try { $r = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/api/state' -TimeoutSec 2; if ($null -ne $r.student -and $null -ne $r.metrics -and $null -ne $r.subjects -and $null -ne $r.tasks) { exit 0 } } catch { }; exit 1" >nul 2>nul
if errorlevel 1 (
    echo Starting Smart Study Planner server...
    start "Smart Study Planner Server" /min java --add-modules jdk.httpserver "-Dsmartstudyplanner.dataDir=%DATA_DIR%" "-Dsmartstudyplanner.webDir=%WEB_DIR%" -cp "%~dp0out" smartstudyplanner.web.WebServer
)

echo Waiting for the local server...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ready = $false; for ($i = 0; $i -lt 40; $i++) { try { $r = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/api/state' -TimeoutSec 1; if ($null -ne $r.student -and $null -ne $r.metrics -and $null -ne $r.subjects -and $null -ne $r.tasks) { $ready = $true; break } } catch { }; Start-Sleep -Milliseconds 500 }; if (-not $ready) { Write-Error 'The planner server did not become ready. Check the Smart Study Planner Server window.'; exit 1 }"
if errorlevel 1 exit /b 1

set "CHROME=%ProgramFiles%\Google\Chrome\Application\chrome.exe"
if not exist "%CHROME%" set "CHROME=%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe"
if not exist "%CHROME%" set "CHROME=%LOCALAPPDATA%\Google\Chrome\Application\chrome.exe"
if not exist "%CHROME%" (
    echo ERROR: Google Chrome was not found. The server is running at %URL%
    exit /b 1
)

start "" "%CHROME%" --new-tab "%URL%"
echo Opened Smart Study Planner in Google Chrome.
exit /b 0
