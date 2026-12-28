# Sakuei Studio — Windows Standalone Desktop App Launcher
# Starts sakuei.exe serve in the background (if not already running) and opens
# a chromeless Edge/WebView2 or Chrome app window for native desktop UX.

param(
    [int]$Port = 7842,
    [string]$DataDir = "$PSScriptRoot\..\sakuei-data",
    [switch]$LanAccess
)

$ErrorActionPreference = "Stop"
$RepoRoot = Resolve-Path "$PSScriptRoot\.."
$Bin = Join-Path $RepoRoot "sakuei.exe"
if (-not (Test-Path $Bin)) {
    $Bin = Join-Path $RepoRoot "sakuei"
}
if (-not (Test-Path $Bin)) {
    Write-Error "sakuei.exe not found. Run .\windows\build-windows.ps1 first."
    exit 1
}

$HostBind = if ($LanAccess) { "0.0.0.0" } else { "127.0.0.1" }
$HealthUrl = "http://127.0.0.1:$Port/api/health"
$AppUrl = "http://127.0.0.1:$Port"

function Test-SakueiHealth {
    try {
        $resp = Invoke-RestMethod -Uri $HealthUrl -TimeoutSec 2 -ErrorAction Stop
        return $resp.ok -eq $true
    } catch {
        return $false
    }
}

if (-not (Test-SakueiHealth)) {
    # Refresh PATH from Machine + User registry so newly installed ffmpeg/espeak-ng/piper are visible
    $machinePath = [System.Environment]::GetEnvironmentVariable("Path", "Machine")
    $userPath = [System.Environment]::GetEnvironmentVariable("Path", "User")
    $env:Path = (@($machinePath, $userPath) | Where-Object { $_ }) -join ";"

    Write-Host "Starting Sakuei Studio server on ${HostBind}:${Port}..." -ForegroundColor Cyan
    $DataAbs = [System.IO.Path]::GetFullPath($DataDir)
    New-Item -ItemType Directory -Path $DataAbs -Force | Out-Null
    $OutLog = Join-Path $DataAbs "server.log"
    $ErrLog = Join-Path $DataAbs "server-err.log"
    $proc = Start-Process -FilePath $Bin `
        -ArgumentList @("serve", "--host", $HostBind, "--port", "$Port", "--data", $DataAbs) `
        -WindowStyle Hidden `
        -PassThru `
        -RedirectStandardOutput $OutLog `
        -RedirectStandardError $ErrLog
    $deadline = (Get-Date).AddSeconds(15)
    while ((Get-Date) -lt $deadline) {
        if (Test-SakueiHealth) { break }
        if ($proc.HasExited) { break }
        Start-Sleep -Milliseconds 300
    }
    if (-not (Test-SakueiHealth)) {
        $errText = if (Test-Path $ErrLog) { (Get-Content $ErrLog -Raw).Trim() } else { "" }
        if ($errText) {
            Write-Warning "Sakuei server failed to start: $errText"
        } else {
            Write-Warning "Sakuei server did not respond on $HealthUrl within 15s (see $OutLog and $ErrLog)."
        }
    }
}

# Launch chromeless desktop app window (Edge preferred, then Chrome, then default browser)
$EdgePaths = @(
    "${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe",
    "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe"
)
$ChromePaths = @(
    "$env:ProgramFiles\Google\Chrome\Application\chrome.exe",
    "${env:ProgramFiles(x86)}\Google\Chrome\Application\chrome.exe"
)

$Edge = $EdgePaths | Where-Object { Test-Path $_ } | Select-Object -First 1
$Chrome = $ChromePaths | Where-Object { Test-Path $_ } | Select-Object -First 1

if ($Edge) {
    Start-Process -FilePath $Edge -ArgumentList @("--app=$AppUrl", "--window-size=1440,900")
} elseif ($Chrome) {
    Start-Process -FilePath $Chrome -ArgumentList @("--app=$AppUrl", "--window-size=1440,900")
} else {
    Start-Process $AppUrl
}
