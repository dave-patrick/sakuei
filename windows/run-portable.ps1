# Sakuei Studio — Portable Edition Launcher (Zero Install)
# Keeps all project data, SQLite DB, audio, voices, and renders inside .\sakuei-data next to sakuei.exe.
param(
    [int]$Port = 7842,
    [switch]$LanAccess
)

$ErrorActionPreference = "Stop"
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$rootDir = if (Test-Path (Join-Path $scriptDir "sakuei.exe")) { $scriptDir } else { Split-Path -Parent $scriptDir }
$dataDir = Join-Path $rootDir "sakuei-data"

New-Item -ItemType Directory -Path $dataDir -Force | Out-Null
Write-Host "Starting Sakuei Studio Portable (data: $dataDir)" -ForegroundColor Cyan

$launchScript = Join-Path $rootDir "launch-sakuei.ps1"
if (-not (Test-Path $launchScript)) {
    $launchScript = Join-Path $rootDir "windows\launch-sakuei.ps1"
}
if (-not (Test-Path $launchScript)) {
    Write-Error "launch-sakuei.ps1 not found under $rootDir."
    exit 1
}

if ($LanAccess) {
    & $launchScript -Port $Port -DataDir $dataDir -LanAccess
} else {
    & $launchScript -Port $Port -DataDir $dataDir
}
