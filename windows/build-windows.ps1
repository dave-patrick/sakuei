# Sakuei Studio — Windows Native Build Script
# Checks Blood compiler, FFmpeg, and eSpeak NG, then builds sakuei.exe.

$ErrorActionPreference = "Stop"
$RepoRoot = Resolve-Path "$PSScriptRoot\.."

function Check-Tool($Name, $WingetHint) {
    if (Get-Command $Name -ErrorAction SilentlyContinue) {
        Write-Host "[OK] $Name found" -ForegroundColor Green
        return $true
    } else {
        Write-Host "[MISSING] $Name — install with: $WingetHint" -ForegroundColor Yellow
        return $false
    }
}

$hasBlood = Check-Tool "blood" "See https://blood-lang.org installation instructions"
$null = Check-Tool "ffmpeg" "winget install Gyan.FFmpeg"
$null = Check-Tool "espeak-ng" "winget install eSpeak-NG.eSpeak-NG"

if (-not $hasBlood) {
    Write-Error "Blood compiler is required to build sakuei.exe."
    exit 1
}

Push-Location $RepoRoot
try {
    Write-Host "Running Blood checks & tests..." -ForegroundColor Cyan
    blood test
    blood check
    Write-Host "Building sakuei.exe (release)..." -ForegroundColor Cyan
    blood build --release -o sakuei.exe
    Write-Host "Built: $RepoRoot\sakuei.exe" -ForegroundColor Green
    Write-Host "Launch with: .\windows\launch-sakuei.ps1" -ForegroundColor Cyan
} finally {
    Pop-Location
}
