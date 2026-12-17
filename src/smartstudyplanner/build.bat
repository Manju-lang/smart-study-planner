@echo off
setlocal EnableDelayedExpansion
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo ERROR: JDK 17 or newer is required. javac was not found on PATH.
    exit /b 1
)

for /f "tokens=2" %%V in ('javac -version 2^>^&1') do set "JAVAC_VERSION=%%V"
for /f "tokens=1 delims=." %%V in ("%JAVAC_VERSION%") do set "JAVA_MAJOR=%%V"
if not defined JAVA_MAJOR (
    echo ERROR: Could not determine the Java compiler version.
    exit /b 1
)
if %JAVA_MAJOR% LSS 17 (
    echo ERROR: Java 17 or newer is required. Found javac %JAVAC_VERSION%.
    exit /b 1
)

set "OUT_DIR=%~dp0out"
set "SOURCE_LIST=%TEMP%\smart-study-planner-sources-%RANDOM%.txt"
if not exist "%OUT_DIR%" mkdir "%OUT_DIR%"
if errorlevel 1 (
    echo ERROR: Could not create the output folder "%OUT_DIR%".
    exit /b 1
)

for /r %%F in (*.java) do (
    set "SOURCE_PATH=%%F"
    echo "!SOURCE_PATH:\=\\!">>"%SOURCE_LIST%"
)
javac --release 17 --add-modules jdk.httpserver -encoding UTF-8 -d "%OUT_DIR%" @"%SOURCE_LIST%"
set "BUILD_RESULT=%ERRORLEVEL%"
del "%SOURCE_LIST%" >nul 2>nul
if not "%BUILD_RESULT%"=="0" (
    echo ERROR: Compilation failed.
    exit /b %BUILD_RESULT%
)

echo Build successful. Compiled classes are in "%OUT_DIR%".
exit /b 0
