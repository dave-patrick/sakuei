# Sakuei Studio — Windows Environment Bootstrapper (v0.8.1)
# Installs FFmpeg, eSpeak NG, and Piper neural TTS (+ en_US-lessac-medium voice),
# refreshes PATH, logs output, and prints a clear health summary.

param(
    [switch]$SkipPiper,
    [string]$DataDir = "$PSScriptRoot\..\sakuei-data"
)

$ErrorActionPreference = "Continue"
$DataAbs = [System.IO.Path]::GetFullPath($DataDir)
New-Item -ItemType Directory -Path $DataAbs -Force | Out-Null
$LogFile = Join-Path $DataAbs "setup-windows.log"

Start-Transcript -Path $LogFile -Force | Out-Null

function Refresh-SessionPath {
    $machinePath = [System.Environment]::GetEnvironmentVariable("Path", "Machine")
    $userPath = [System.Environment]::GetEnvironmentVariable("Path", "User")
    $env:Path = (@($machinePath, $userPath) | Where-Object { $_ }) -join ";"
}

function Add-UserPathIfMissing {
    param([string]$Dir)
    if (-not (Test-Path $Dir)) { return }
    $userPath = [System.Environment]::GetEnvironmentVariable("Path", "User")
    if (-not $userPath) { $userPath = "" }
    $entries = $userPath -split ";" | Where-Object { $_.Trim() -ne "" }
    if ($entries -notcontains $Dir) {
        $newPath = (@($entries + $Dir) | Select-Object -Unique) -join ";"
        [System.Environment]::SetEnvironmentVariable("Path", $newPath, "User")
        Write-Host "[PATH] Added $Dir to User PATH" -ForegroundColor Cyan
    }
    if (($env:Path -split ";") -notcontains $Dir) {
        $env:Path = "$Dir;$env:Path"
    }
}

function Ensure-WingetPackage {
    param([string]$Id, [string]$CommandName)
    Refresh-SessionPath
    if (Get-Command $CommandName -ErrorAction SilentlyContinue) {
        Write-Host "[OK] $CommandName already on PATH" -ForegroundColor Green
        return $true
    }
    if (-not (Get-Command winget -ErrorAction SilentlyContinue)) {
        Write-Warning "winget not found. Please install $Id manually."
        return $false
    }
    Write-Host "Installing $Id via winget..." -ForegroundColor Yellow
    winget install --id $Id --exact --accept-source-agreements --accept-package-agreements
    Refresh-SessionPath
    if (Get-Command $CommandName -ErrorAction SilentlyContinue) {
        Write-Host "[OK] $CommandName installed successfully" -ForegroundColor Green
        return $true
    }
    Write-Warning "$CommandName was not detected on PATH yet. A restart of Sakuei Studio (or Windows) may be required."
    return $false
}

Write-Host "=== Sakuei Studio Windows Setup (v0.8.1) ===" -ForegroundColor Cyan
Write-Host "Log file: $LogFile" -ForegroundColor DarkGray
Write-Host "Data dir: $DataAbs" -ForegroundColor DarkGray
Write-Host ""

$hasFfmpeg = Ensure-WingetPackage -Id "Gyan.FFmpeg" -CommandName "ffmpeg"
$hasEspeak = Ensure-WingetPackage -Id "eSpeak-NG.eSpeak-NG" -CommandName "espeak-ng"

# Check standard eSpeak NG install folder if PATH hasn't propagated yet
if (-not $hasEspeak -and (Test-Path "C:\Program Files\eSpeak NG\espeak-ng.exe")) {
    Add-UserPathIfMissing "C:\Program Files\eSpeak NG"
    $hasEspeak = $true
}

$hasPiper = $false
if (-not $SkipPiper) {
    $python = Get-Command python -ErrorAction SilentlyContinue
    if (-not $python) { $python = Get-Command python3 -ErrorAction SilentlyContinue }
    if ($python) {
        if (-not (Get-Command piper -ErrorAction SilentlyContinue)) {
            Write-Host "Installing Piper neural TTS via pip..." -ForegroundColor Yellow
            & $python.Source -m pip install --user --upgrade piper-tts
        } else {
            Write-Host "[OK] piper already on PATH" -ForegroundColor Green
        }
        # Locate Python user Scripts folder so piper.exe is added to User PATH automatically
        try {
            $userBase = (& $python.Source -m site --user-base 2>$null).Trim()
            if ($userBase) {
                $userScripts = Join-Path $userBase "Scripts"
                if (Test-Path (Join-Path $userScripts "piper.exe")) {
                    Add-UserPathIfMissing $userScripts
                }
            }
        } catch { }
        # Fallback scan of %APPDATA%\Python\Python*\Scripts
        if (-not (Get-Command piper -ErrorAction SilentlyContinue)) {
            $pyScripts = Get-ChildItem -Path "$env:APPDATA\Python\Python*\Scripts\piper.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
            if ($pyScripts) {
                Add-UserPathIfMissing $pyScripts.DirectoryName
            }
        }
        Refresh-SessionPath
        $hasPiper = [bool](Get-Command piper -ErrorAction SilentlyContinue)
    } else {
        Write-Warning "Python not found on PATH; skipping piper-tts install. Install Python 3.10+ from python.org or winget install Python.Python.3.12, then re-run this script."
    }

    # Pre-download default neural voice (en_US-lessac-medium) if sakuei.exe is present
    $Bin = Join-Path (Resolve-Path "$PSScriptRoot\..") "sakuei.exe"
    if (-not (Test-Path $Bin)) { $Bin = Join-Path $PSScriptRoot "sakuei.exe" }
    if ($hasPiper -and (Test-Path $Bin)) {
        Write-Host "Downloading default Piper neural voice (en_US-lessac-medium)..." -ForegroundColor Yellow
        $mcpCall = '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"sakuei_install_piper_voice","arguments":{"voice_id":"en_US-lessac-medium"}}}'
        $mcpCall | & $Bin mcp --data $DataAbs | Out-Null
        Write-Host "[OK] Piper neural voice ready in $DataAbs" -ForegroundColor Green
    }
}

Write-Host ""
Write-Host "=== Dependency Summary ===" -ForegroundColor Cyan
Write-Host ("  FFmpeg:    " + $(if ($hasFfmpeg) { "READY" } else { "MISSING (restart terminal or check winget)" })) -ForegroundColor $(if ($hasFfmpeg) { "Green" } else { "Yellow" })
Write-Host ("  eSpeak NG: " + $(if ($hasEspeak) { "READY" } else { "MISSING (restart terminal or check winget)" })) -ForegroundColor $(if ($hasEspeak) { "Green" } else { "Yellow" })
Write-Host ("  Piper TTS: " + $(if ($hasPiper)  { "READY" } else { "NOT INSTALLED (optional; requires Python)" })) -ForegroundColor $(if ($hasPiper) { "Green" } else { "Yellow" })
Write-Host "  Log saved: $LogFile" -ForegroundColor DarkGray
Write-Host ""
Write-Host "Restart Sakuei Studio, then open Settings -> Refresh Health to verify." -ForegroundColor Cyan

Stop-Transcript | Out-Null

if (-not ($hasFfmpeg -and $hasEspeak)) {
    Write-Host ""
    Write-Host "Press Enter to close this window..." -ForegroundColor Yellow
    Read-Host | Out-Null
}
