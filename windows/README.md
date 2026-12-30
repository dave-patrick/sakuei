# Sakuei Studio for Windows

Run **Sakuei (作映)** as a native standalone desktop app on Windows 10/11 with Sakuei charcoal styling, aspect presets, ASS word-highlight captions, custom fonts, logos, wordmarks, neural voiceovers, and MCP agentic control.

## One-Command Environment Setup

Run the bootstrapper script to install **FFmpeg**, **eSpeak NG**, and optional **Piper neural TTS** (`en_US-lessac-medium`):

```powershell
.\windows\setup-windows.ps1
```

(Pass `-SkipPiper` if you only need FFmpeg + eSpeak NG or cloud TTS.)

Or install prerequisites manually via `winget`:

```powershell
winget install Gyan.FFmpeg
winget install eSpeak-NG.eSpeak-NG
```

Install the Blood toolchain (`blood v0.0.25+`) if building from source.

## Build Native Binary (`sakuei.exe`)

```powershell
.\windows\build-windows.ps1
```

Or manually:

```powershell
blood pkg fetch
blood build --release -o sakuei.exe
```

## Launch Desktop App Window

```powershell
.\windows\launch-sakuei.ps1
```

This starts `sakuei.exe serve --port 7842` in the background and opens a chromeless Microsoft Edge/WebView2 standalone desktop window (`--app=http://127.0.0.1:7842`).

### Expose to Android Companion / LAN

Pass `-LanAccess` to bind on `0.0.0.0:7842` so your Android phone or tablet on the same Wi-Fi/Tailscale network can connect (or tap **DISCOVER LAN** in the Android app):

```powershell
.\windows\launch-sakuei.ps1 -LanAccess
```

## Windows MCP Integration

Point Claude Desktop, Cursor, or Antigravity to the native binary:

```json
{
  "mcpServers": {
    "sakuei": {
      "command": "C:\\path\\to\\sakuei.exe",
      "args": ["mcp", "--data", "C:\\path\\to\\sakuei-data"]
    }
  }
}
```

## Portable Edition (Zero Install)

Download **`sakuei-portable-windows-x64.zip`**, extract it anywhere (USB drive, Desktop, `D:\Sakuei`), and double-click **`Sakuei-Portable.bat`** (or run `.\run-portable.ps1`).

The portable archive bundles:
- `sakuei.exe` (server, embedded SQLite DB, CLI, MCP server)
- `bin\ffmpeg.exe` and `bin\ffprobe.exe` (static H.264/AAC rendering and audio probing)
- `bin\espeak-ng\` (offline TTS binary, DLL, and `espeak-ng-data`)
- `bin\piper\` (standalone Piper neural TTS binary and ONNX runtime DLLs; download voices into `sakuei-data\voices` from Studio or `sakuei piper install`)

`launch-sakuei.ps1` prepends `bin\*` to its own process-local `PATH` and sets `ESPEAK_DATA_PATH` without modifying your Windows system or user `PATH`. All projects, SQLite data, audio, voices, and renders stay self-contained inside `.\sakuei-data` next to `sakuei.exe`.

Stock media search (NASA, Wikimedia Commons, Pexels), cloud TTS/image/video adapters, and LAN IP discovery run without requiring `sh`, `jq`, or `base64`.

## Windows Installer (Inno Setup)

Download the pre-built **`sakuei-setup-windows-x64.exe`** directly from GitHub Releases, or compile locally (`sakuei-setup-windows-x64-v0.10.0.exe`) with [Inno Setup](https://jrsoftware.org/isinfo.php):

```powershell
iscc .\windows\sakuei.iss
```

## CI Build & Releases

`.github/workflows/release.yml` builds, tests, and smoke-tests `sakuei.exe` on `windows-latest`, compiling `sakuei-setup-windows-x64.exe` with Inno Setup and bundling `sakuei.exe`, `launch-sakuei.ps1`, `setup-windows.ps1`, and `sakuei.iss` into `sakuei-windows-x64.zip` on every push to `main` and every `v*` GitHub Release.
