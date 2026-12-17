#requires -Version 5.1
<#
    Builds the application, compiles the self-test suite and runs all test groups.
#>

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$outDir = Join-Path $root "out"
$testSrc = Join-Path $root "tests\smartstudyplanner\PlannerSelfTest.java"
$testOut = Join-Path $root "out-test"

& (Join-Path $PSScriptRoot "build.ps1")
if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath (Join-Path $outDir "smartstudyplanner\Main.class"))) {
    Write-Error "Build step failed."
    exit 1
}

if (-not (Test-Path -LiteralPath $testSrc)) {
    Write-Error "Test source not found: $testSrc"
    exit 1
}

Write-Host "Compiling self-tests..."
if (Test-Path -LiteralPath $testOut) {
    Remove-Item -LiteralPath $testOut -Recurse -Force
}
New-Item -ItemType Directory -Path $testOut -Force | Out-Null

& javac --release 17 -encoding UTF-8 -cp $outDir -d $testOut $testSrc
if ($LASTEXITCODE -ne 0) {
    Write-Error "Test compilation failed with exit code $LASTEXITCODE."
    exit $LASTEXITCODE
}

Write-Host "Running self-tests..."
Push-Location $root
try {
    & java -cp "$outDir;$testOut" smartstudyplanner.PlannerSelfTest
    $testExit = $LASTEXITCODE
} finally {
    Pop-Location
}

if ($testExit -ne 0) {
    Write-Error "Self-tests failed with exit code $testExit."
    exit $testExit
}

Write-Host ""
Write-Host "All self-tests passed."
