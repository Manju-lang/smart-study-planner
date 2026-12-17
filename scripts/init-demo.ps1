#requires -Version 5.1
<#
    Rebuilds the application, wipes the existing data\ folder and writes a fresh,
    date-relative demo data set into data\.
#>

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$jarPath = Join-Path $root "dist\SmartStudyPlanner.jar"

& (Join-Path $PSScriptRoot "build.ps1")
if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $jarPath)) {
    Write-Error "Build step failed."
    exit 1
}

Write-Host "Regenerating demo data..."
Push-Location $root
try {
    & java -jar $jarPath --init-demo
    $appExit = $LASTEXITCODE
} finally {
    Pop-Location
}

if ($appExit -ne 0) {
    Write-Error "Demo data initialisation failed with exit code $appExit."
    exit $appExit
}

Write-Host ""
Write-Host "Demo data is ready in $(Join-Path $root 'data')."
