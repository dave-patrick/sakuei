# Sakuei Studio — Windows Environment Bootstrapper (v0.4.0)
# Installs FFmpeg, eSpeak NG, and optional Piper neural TTS + en_US-lessac-medium voice.

param(
    [switch]$SkipPiper,
    [string]$DataDir = "$PSScriptRoot\..\sakuei-data"
)

$ErrorActionPreference = "Stop"

Write-Host "=== Sakuei Studio Windows Setup (v0.4.0) ===" -ForegroundColor Cyan

function Ensure-WingetPackage {
    param([string]$Id, [string]$CommandName)
    if (Get-Command $CommandName -ErrorAction SilentlyContinue) {
        Write-Host "[OK] $CommandName already on PATH" -ForegroundColor Green
        return
    }
    if (-not (Get-Command winget -ErrorAction SilentlyContinue)) {
        Write-Warning "winget not found. Please install $Id manually."
        return
    }
    Write-Host "Installing $Id via winget..." -ForegroundColor Yellow
    winget install --id $Id --exact --accept-source-agreements --accept-package-agreements
}

Ensure-WingetPackage -Id "Gyan.FFmpeg" -CommandName "ffmpeg"
Ensure-WingetPackage -Id "eSpeak-NG.eSpeak-NG" -CommandName "espeak-ng"

if (-not $SkipPiper) {
    $python = Get-Command python -ErrorAction SilentlyContinue
    if (-not $python) { $python = Get-Command python3 -ErrorAction SilentlyContinue }
    if ($python) {
        if (-not (Get-Command piper -ErrorAction SilentlyContinue)) {
            Write-Host "Installing Piper neural TTS via pip..." -ForegroundColor Yellow
            & $python.Source -m pip install --user piper-tts
        } else {
            Write-Host "[OK] piper already on PATH" -ForegroundColor Green
        }
    } else {
        Write-Warning "Python not found; skipping piper-tts install (eSpeak NG and cloud TTS still work)."
    }

    # Pre-download default neural voice (en_US-lessac-medium) if sakuei.exe is present
    $Bin = Join-Path (Resolve-Path "$PSScriptRoot\..") "sakuei.exe"
    if (-not (Test-Path $Bin)) { $Bin = Join-Path $PSScriptRoot "sakuei.exe" }
    if (Test-Path $Bin) {
        Write-Host "Downloading default Piper neural voice (en_US-lessac-medium)..." -ForegroundColor Yellow
        $DataAbs = [System.IO.Path]::GetFullPath($DataDir)
        $mcpCall = '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"sakuei_install_piper_voice","arguments":{"voice_id":"en_US-lessac-medium"}}}'
        $mcpCall | & $Bin mcp --data $DataAbs | Out-Null
        Write-Host "[OK] Piper neural voice ready in $DataAbs" -ForegroundColor Green
    }
}

Write-Host ""
Write-Host "Setup complete! Launch Sakuei Studio with:" -ForegroundColor Cyan
Write-Host "  .\windows\launch-sakuei.ps1" -ForegroundColor White
Write-Host "Or expose to Android / LAN:" -ForegroundColor Cyan
Write-Host "  .\windows\launch-sakuei.ps1 -LanAccess" -ForegroundColor White
