#requires -Version 5.1
<#
    Rebuilds the application JAR and launches the Smart Study Planner GUI.
    Extra arguments are passed through, for example:  .\scripts\run.ps1 --help
#>

param(
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$AppArgs
)

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$jarPath = Join-Path $root "dist\SmartStudyPlanner.jar"

& (Join-Path $PSScriptRoot "build.ps1")
if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $jarPath)) {
    Write-Error "Build step failed."
    exit 1
}

Push-Location $root
try {
    & java -jar $jarPath @AppArgs
    $appExit = $LASTEXITCODE
} finally {
    Pop-Location
}
exit $appExit
