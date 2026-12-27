# Sakuei Studio for Windows

Run **Sakuei (作映)** as a native standalone desktop app on Windows 10/11 with Quantos charcoal styling, custom fonts, logos, wordmarks, voiceover synthesis, and MCP agentic control.

## Prerequisites

Install FFmpeg and eSpeak NG via `winget`:

```powershell
winget install Gyan.FFmpeg
winget install eSpeak-NG.eSpeak-NG
```

Install the Blood toolchain (`blood v0.0.25+`) so `blood` is on your `PATH`.

## Build Native Binary (`sakuei.exe`)

```powershell
.\windows\build-windows.ps1
```

Or manually:

```powershell
blood build --release -o sakuei.exe
```

## Launch Desktop App Window

```powershell
.\windows\launch-sakuei.ps1
```

This starts `sakuei.exe serve --port 7842` in the background and opens a chromeless Microsoft Edge/WebView2 standalone desktop window (`--app=http://127.0.0.1:7842`).

### Expose to Android Companion / LAN

Pass `-LanAccess` to bind on `0.0.0.0:7842` so your Android phone or tablet on the same Wi-Fi/Tailscale network can open Sakuei:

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

## CI build

`.github/workflows/release.yml` builds `sakuei.exe` on `windows-latest` and uploads `sakuei-windows-x64.zip` automatically on every push to `main` and version tags. It downloads the official Blood Windows release (`https://github.com/anomalyco/blood/releases/download/v0.0.25/blood-0.0.25-windows-x86_64.zip`) by default; you can optionally override it via the `BLOOD_INSTALL_URL` repository variable. Linux cross-linking is not supported (needs the MSVC SDK libs).
