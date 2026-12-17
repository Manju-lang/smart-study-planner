#requires -Version 5.1
<#
    Compiles every Java source file under src\ with the Java 17 language/API level
    and packages the application into dist\SmartStudyPlanner.jar.
#>

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$srcDir = Join-Path $root "src"
$outDir = Join-Path $root "out"
$distDir = Join-Path $root "dist"
$jarPath = Join-Path $distDir "SmartStudyPlanner.jar"

if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    Write-Error "javac was not found on PATH. Install JDK 17 or newer and try again."
    exit 1
}
if (-not (Get-Command jar -ErrorAction SilentlyContinue)) {
    Write-Error "jar was not found on PATH. Install JDK 17 or newer and try again."
    exit 1
}

Write-Host "Compiling sources for Java 17..."
if (Test-Path -LiteralPath $outDir) {
    Remove-Item -LiteralPath $outDir -Recurse -Force
}
New-Item -ItemType Directory -Path $outDir -Force | Out-Null

$mainClass = "smartstudyplanner.Main"
$sourceFiles = @(
    Get-ChildItem -LiteralPath $srcDir -Recurse -Filter "*.java" |
        Sort-Object FullName |
        ForEach-Object { $_.FullName }
)

if ($sourceFiles.Count -eq 0) {
    Write-Error "No .java files found under $srcDir"
    exit 1
}

& javac --release 17 -encoding UTF-8 -d $outDir @sourceFiles
if ($LASTEXITCODE -ne 0) {
    Write-Error "Compilation failed with exit code $LASTEXITCODE."
    exit $LASTEXITCODE
}

New-Item -ItemType Directory -Path $distDir -Force | Out-Null
& jar --create --file $jarPath --main-class $mainClass -C $outDir .
if ($LASTEXITCODE -ne 0) {
    Write-Error "Packaging failed with exit code $LASTEXITCODE."
    exit $LASTEXITCODE
}

Write-Host ""
Write-Host "Build successful."
Write-Host "  Classes : $outDir"
Write-Host "  JAR     : $jarPath"
