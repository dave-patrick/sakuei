<p align="center">
  <img src="branding/sakuei-wordmark.jpg" alt="Sakuei Studio" width="420" />
</p>

<p align="center">
  <img src="branding/sakuei-hero.jpg" alt="Sakuei Studio — Agentic Film & Montage Studio" width="900" />
</p>

# Sakuei (作映)

> **Self-contained, native agentic film & montage studio written in [Blood](https://blood-lang.org), visually aligned with Quantos, with configurable MCP control, Brand Kits, voiceover scripts, ASS word-highlight captions, and FFmpeg H.264/AAC rendering.**
>
> *Sakuei* (作映) combines Japanese *saku* (作, craft/create) and *ei* (映, film/project). Built by Atomic 22 Industries.

---

## Highlights (`v0.6.0`)

- **Single Native Binary (Blood v0.0.25):** Zero Python/Node runtime dependencies for core Studio. Embedded SQLite store, embedded HTTP server, embedded Studio UI, and native MCP JSON-RPC 2.0 server in one executable for **Linux**, **macOS (arm64)**, and **Windows (x64)**.
- **Quantos Visual Parity:** Exact charcoal design system (`#2a2b2d` / `#252628` / `#202123`, `#78b6ff` blue accent), Dark/Light theme toggle, 6 accent presets (`blue`, `teal`, `green`, `violet`, `amber`, `rose`), `Source Sans 3` + `IBM Plex Mono` + `Chakra Petch` typography, and flat geometric `SAKUEI` lockup.
- **Interactive NLE Timeline, Shortcuts & Undo/Redo:** Scrubbing time ruler, live playhead, drag-to-resize clip edges, continuous `▶ Play` storyboard preview, **Undo/Redo history** (`Ctrl+Z` / `Ctrl+Shift+Z` / `↶` `↷`), keyboard shortcuts (`Space` play/pause, `←`/`→` scrubbing), and 1-click **Batch 3-Aspect Export** (`16:9`, `9:16`, `1:1`).
- **EBU R128 Audio Mastering & Sidechain Ducking:** Configurable loudness normalization (`-14` / `-16` / `-23 LUFS` or Off) via FFmpeg `loudnorm` and automatic **`sidechaincompress` music ducking** under voiceovers.
- **Auto-Generated `.words.json` Karaoke & Multi-Speaker Scripts:** Author dialogue scenes with `SPEAKER: Name | voice_id` and `VOICE:` in **YAML (`scenes:`)** or **Markdown**. Automatically writes acoustic-aligned **`.words.json` forced-alignment sidecars** (via FFmpeg `silencedetect` + syllable weighting, preserving user-supplied Whisper sidecars) for Brand-Kit-styled ASS `\kf` karaoke captions.
- **Generative Video, Auto-Illustrate & Neural TTS:** Supports `gemini-veo` (Veo 2) and `fal-video` (Minimax) in `MediaProvider`, 1-click **Auto-Illustrate** B-roll pairing (`sakuei_auto_illustrate` + Studio button), offline **Piper Neural TTS** (`en_US-lessac-medium`, `en_US-amy-medium`, `en_US-ryan-medium`, `en_GB-alba-medium`), `espeak-ng`, OpenAI TTS, and Gemini TTS.
- **Live Render Progress & MCP `notifications/progress`:** Stage-by-stage render progress via `progress.json`, SSE stream (`/api/projects/{id}/render-progress/stream`), Studio progress bar, and standard MCP `notifications/progress` when `params._meta.progressToken` is supplied.
- **MCP Observability, Cost Estimator & Guardrails:** Persistent **`mcp_audit_log`** recording every tool invocation with status & latency, **dry-run cost estimator** (`sakuei_estimate_project_cost`), tool allow/deny lists, per-project budget caps, and **24-hour global daily spend caps** (`daily_budget_cents`).
- **Brand Kits & Reusable Presets:** Configure custom uploaded **`.ttf`/`.otf` fonts** (or Linux/Windows/macOS system fonts), 4-color palette, corner **logo** (position/scale/opacity), typographic or image **wordmark**, and save/apply **Brand Kit Presets** across projects.
- **Zero-Config LAN, Windows Setup `.exe` & Android APK:** Built-in `mdns.blood` LAN IPv4 detection and `_sakuei._tcp.` mDNS broadcast (`avahi-publish-service` / `dns-sd`), `GET /api/network/info`, CI-built **Inno Setup Windows installer** (`sakuei-setup-windows-x64.exe`), `windows/setup-windows.ps1`, chromeless Edge/WebView2 launcher (`windows/launch-sakuei.ps1`), and native Android Kotlin companion APK (`0.6.0`).

---

## Quick Start

### Prerequisites
- **Blood** `v0.0.25+` (for building from source)
- **FFmpeg** (`ffmpeg` + `ffprobe`, with `libass` / `ass` filter) — H.264/AAC rendering with `xfade`, `acrossfade`, ASS captions, and animated overlays
- **Piper Neural TTS** (`pip install piper-tts`, optional) — studio-quality `$0.00` offline neural voices installed via Studio or `sakuei piper install`
- **eSpeak NG** (`espeak-ng`) — instant fallback offline speech synthesis
- `curl` & `jq` — used for voice/stock downloads and optional cloud media/TTS APIs

### Build, Test & Run

```bash
blood pkg fetch
blood check && blood test && blood lint
blood build --release -o sakuei

# Optional: install a free offline Piper neural voice (~63 MB)
./sakuei piper install en_US-lessac-medium --data ./sakuei-data

# Generate a branded, neural-voiced showcase MP4 (ASS highlight captions + xfade + animated lower-thirds) + synced SRT
./sakuei demo --data ./sakuei-data

# Launch Sakuei Studio (Web UI + REST API + HTTP /mcp)
./sakuei serve --port 7842 --data ./sakuei-data
```

---

## Configurable Agentic Control via MCP

Sakuei ships a native **Model Context Protocol (MCP)** JSON-RPC 2.0 server over **both stdio and HTTP**:

- **Stdio:** `sakuei mcp [--policy auto|gated|readonly] [--no-cloud] [--no-destructive] [--deny-tools CSV] [--allow-tools CSV] [--budget-cents N] [--daily-budget-cents N] [--data ./sakuei-data]`
- **HTTP:** `POST http://127.0.0.1:7842/mcp`
- **Registry & Audit REST:** `GET /api/mcp/tools`, `GET /api/mcp/limits`, `GET /api/mcp/audit`

### Claude Desktop / Cursor / Antigravity Config

```json
{
  "mcpServers": {
    "sakuei": {
      "command": "sakuei",
      "args": ["mcp", "--data", "./sakuei-data"]
    }
  }
}
```

### Guardrails, Budgets & Audit Log

Editable live from **MCP Control Center** in the Studio UI, via `PUT /api/mcp/config` & `PUT /api/mcp/limits`, or via CLI flags:

| Setting | CLI Flag | Effect |
| --- | --- | --- |
| `policy_mode` | `--policy auto\|gated\|readonly` | `auto`: full autonomy · `gated`: requires approved gates before rendering · `readonly`: inspect & search only |
| `allow_cloud_providers` | `--no-cloud` | Block paid cloud media/TTS providers when disabled |
| `allow_destructive` | `--no-destructive` | Block `sakuei_delete_project` when disabled |
| `denied_tools` | `--deny-tools CSV` | Comma-separated MCP tool names always blocked |
| `allowed_tools` | `--allow-tools CSV` | Optional allow-list (when non-empty, only listed tools may run) |
| `project_budget_cents` | `--budget-cents N` | Per-project spend cap in cents (`0` = unlimited) |
| `daily_budget_cents` | `--daily-budget-cents N` | Rolling 24-hour global spend cap in cents (`0` = unlimited) |

Every MCP `tools/call` invocation (allowed, blocked, or errored) is logged in `mcp_audit_log` with arguments summary, status, detail, and execution latency (`duration_ms`), inspectable via the **MCP Audit Log** panel, `GET /api/mcp/audit`, or MCP resource `sakuei://mcp-audit`.

### MCP Tool Registry (29 Tools)

| Tool | Purpose |
| --- | --- |
| `sakuei_health` | Check FFmpeg, eSpeak NG, providers, and active MCP policy |
| `sakuei_get_mcp_config` | Read active MCP policy & provider defaults |
| `sakuei_list_pipelines` | List built-in and custom YAML pipelines |
| `sakuei_list_fonts` | List available system/custom `.ttf`/`.otf` fonts |
| `sakuei_list_projects` | List all projects in SQLite |
| `sakuei_get_project` | Read full project bundle (Brand Kit, gates, shots, costs, renders) |
| `sakuei_create_project` | Create a new project from a brief + YAML pipeline |
| `sakuei_update_project` | Update title, brief, fps, music mix, `loudnorm_lufs`, and `sidechain_duck` |
| `sakuei_set_aspect_preset` | Switch project aspect ratio (`16:9`, `9:16`, `1:1`, `1080p`, `9:16-hd`) |
| `sakuei_delete_project` | Delete a project (guarded by `allow_destructive`) |
| `sakuei_set_brand_kit` | Configure fonts, colors, logo, wordmark, and lower-thirds |
| `sakuei_list_brand_presets` | List reusable saved Brand Kit presets across all projects |
| `sakuei_save_brand_preset` | Save or update a reusable Brand Kit preset by name |
| `sakuei_apply_brand_preset` | Apply a saved Brand Kit preset to a project |
| `sakuei_apply_script` | Parse YAML/Markdown script (including `SPEAKER:`/`VOICE:`) into scenes with optional auto-voiceover |
| `sakuei_add_shot` | Append a shot with speaker, narration, trim in/out, SFX, overlay graphic, and lower-third |
| `sakuei_update_shot` | Edit any shot field including speaker, Ken Burns motion, clip trim, SFX & audio gain |
| `sakuei_reorder_shots` | Reorder shots on the `V1` timeline |
| `sakuei_set_gate` | Approve or hold a pipeline stage gate |
| `sakuei_generate_asset` | Generate visual asset (`local-procedural`, `gemini`, `openai`, `fal`, `gemini-veo`, `fal-video`) |
| `sakuei_auto_illustrate` | Automatically pair B-roll stock/archival visuals to shots lacking media |
| `sakuei_synthesize_voiceover` | Synthesize shot voiceover (`piper`, `espeak-ng`, `openai`, `gemini`) |
| `sakuei_install_piper_voice` | Download a curated offline Piper neural ONNX voice model |
| `sakuei_search_stock` | Search NASA, Wikimedia Commons, or Pexels stock archives |
| `sakuei_import_stock` | Download and attach an archival item to a shot |
| `sakuei_estimate_project_cost` | Dry-run cost & budget cap check for missing visuals/voiceovers before spending |
| `sakuei_render_project` | Render branded H.264/AAC MP4 (word-aligned ASS or classic captions, `loudnorm`, ducking, `xfade`, SFX) + SRT |
| `sakuei_render_batch` | Batch render multiple aspect presets (e.g. `16:9`, `9:16`, `1:1`) with dimension-tagged outputs |
| `sakuei_get_render_progress` | Poll live render stage, percentage, and active shot (`progress.json`) |

Also exposes **6 MCP resources** (`sakuei://pipelines`, `sakuei://projects`, `sakuei://mcp-config`, `sakuei://mcp-limits`, `sakuei://mcp-audit`, `sakuei://health`), **2 prompts** (`script_template`, `direct_branded_explainer`), and standard **`notifications/progress`** streaming when `params._meta.progressToken` is supplied.

---

## CLI Commands

```text
sakuei serve [--port 7842] [--host 127.0.0.1|0.0.0.0] [--mdns] [--data ./sakuei-data]
sakuei mcp [--policy auto|gated|readonly] [--no-cloud] [--no-destructive] [--deny-tools CSV] [--allow-tools CSV] [--budget-cents N] [--daily-budget-cents N] [--data ./sakuei-data]
sakuei new "<title>" [--brief "<text>"] [--pipeline explainer] [--data ./sakuei-data]
sakuei script <project_id> <script.yaml|script.md> [--auto-voice] [--provider espeak-ng|piper] [--voice en-us]
sakuei list [--data ./sakuei-data]
sakuei pipelines [--data ./sakuei-data]
sakuei approve <project_id> <stage_key> [--notes "<text>"] [--data ./sakuei-data]
sakuei voice <project_id> [--provider espeak-ng|piper|openai|gemini] [--voice en-us] [--data ./sakuei-data]
sakuei piper [list|install <voice_id>] [--data ./sakuei-data]
sakuei render <project_id> [--batch 16:9,9:16,1:1] [--strict] [--no-captions] [--data ./sakuei-data]
sakuei demo [--data ./sakuei-data]
```

---

## Architecture

| Module | Responsibility |
| --- | --- |
| [`model.blood`](model.blood) | Structs, Brand Kit, speaker/mastering/batch/auto-illustrate/network types, MCP policy/limits/audit |
| [`pipelines.blood`](pipelines.blood) | Built-in YAML pipelines, validator, sentence-boundary brief planner |
| [`scripts.blood`](scripts.blood) | YAML & Markdown script parser (`SPEAKER:`/`VOICE:`, VO, captions, overlays, lower-thirds) |
| [`store.blood`](store.blood) | Embedded SQLite schema, automatic migrations & CRUD |
| [`providers.blood`](providers.blood) | `MediaProvider` effect (`local-procedural`, Gemini, OpenAI, fal, `gemini-veo`, `fal-video` via `curl`) |
| [`tts.blood`](tts.blood) | `VoiceProvider` effect (`espeak-ng`, `piper`, OpenAI TTS, Gemini TTS) |
| [`stock.blood`](stock.blood) | `StockProvider` effect (NASA, Wikimedia Commons, Pexels) |
| [`renderer.blood`](renderer.blood) | FFmpeg compositor (aspect presets, word-aligned ASS karaoke, `loudnorm`, `sidechaincompress`, batch export, live `progress.json`) |
| [`mdns.blood`](mdns.blood) | LAN IPv4 detection & zero-config `_sakuei._tcp.` mDNS broadcast (`avahi-publish-service` / `dns-sd`) |
| [`mcp.blood`](mcp.blood) | JSON-RPC 2.0 MCP server (29 tools, 6 resources, 2 prompts, `notifications/progress`, budget caps, audit log) |
| [`server.blood`](server.blood) | Embedded HTTP REST API, `/mcp`, `/api/network/info`, `/render-batch`, `/auto-illustrate`, `/render-progress/stream` |
| [`ui_html.blood`](ui_html.blood) | Quantos-styled Studio UI (NLE timeline scrubbing/resize/play, mastering controls, mobile overlay scaling) |
| [`main.blood`](main.blood) | Unified CLI, HTTP server, and MCP stdio entrypoint |

---

## Platform Guides & CI Releases

- **Windows:** See [`windows/README.md`](windows/README.md) (`setup-windows.ps1`, `build-windows.ps1`, `launch-sakuei.ps1`)
- **Android:** See [`android/README.md`](android/README.md) (PWA + Kotlin WebView companion with adaptive Quantos launcher icon & mDNS LAN discovery)
- **GitHub Actions CI & Releases:** [`.github/workflows/release.yml`](.github/workflows/release.yml) builds, smoke-tests, and uploads `sakuei-linux-x64.tar.gz`, `sakuei-macos-arm64.tar.gz`, `sakuei-windows-x64.zip`, and `sakuei-android` (unit tests + debug & release APKs) on every push to `main`, and publishes a GitHub Release with `SHA256SUMS.txt` on every `v*` tag.

## License

MIT — © 2026 Atomic 22 Industries / Dave Patrick.
