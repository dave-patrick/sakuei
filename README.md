# Sakuei (作映)

> **Self-contained, native agentic film & montage studio written in [Blood](https://blood-lang.org), visually aligned with Quantos, with configurable MCP control, Brand Kits, voiceover scripts, and FFmpeg H.264/AAC rendering.**
>
> *Sakuei* (作映) combines Japanese *saku* (作, craft/create) and *ei* (映, film/project). Built by Atomic 22 Industries.

---

## Highlights

- **Single Native Binary (Blood v0.0.24):** Zero Python/Node runtime dependencies. Embedded SQLite store, embedded HTTP server, embedded Studio UI, and native MCP JSON-RPC 2.0 server in one executable.
- **Quantos Visual Parity:** Exact charcoal design system (`#2a2b2d` / `#252628` / `#202123`, `#78b6ff` blue accent), Dark/Light theme toggle, 6 accent presets (`blue`, `teal`, `green`, `violet`, `amber`, `rose`), `Source Sans 3` + `IBM Plex Mono` + `Chakra Petch` typography, and flat geometric `SAKUEI` lockup.
- **Full Script-to-Voiceover Engine:** Author scene-by-scene screenplays in **YAML (`scenes:`)** or **Markdown (`## Scene`, `VO:`, `CAPTION:`, `VISUAL:`, `DURATION:`, `OVERLAY_STYLE:`, `LOWER_THIRD:`)** and synthesize synchronized voiceover narration automatically via offline `espeak-ng`, `piper`, OpenAI TTS, or Gemini TTS, complete with live Web Audio waveforms and ducked background music mixing.
- **Per-Project Brand Kit:** Configure custom uploaded **`.ttf`/`.otf` fonts** (or system fonts), 4-color palette, corner **logo** (position/scale/opacity), typographic or image **wordmark** (including intro/outro placement), Quantos-styled **lower-thirds**, and per-shot **graphics & screenshots** (`screenshot_frame` bezel, `pip_right`, `pip_left`, `full_graphic`) — previewed live in Studio and composited natively by FFmpeg.
- **Stock & Archival Media:** Keyless public-domain search and 1-click import from **NASA Image & Video Library** and **Wikimedia Commons**, plus optional **Pexels** (`PEXELS_API_KEY`).
- **3-Track NLE Timeline & Approval Gates:** Drag-to-reorder `V1 SHOTS`, `A1 VOICE`, and `T1 SRT` tracks paired with customizable YAML production pipelines (`explainer`, `product-demo`, `documentary-montage`, `short-clip`) and strict human-in-the-loop stage gates.
- **Windows, Android & Web:**
  - **Windows:** Native `sakuei.exe` + standalone chromeless Edge/WebView2 launcher (`windows/launch-sakuei.ps1`).
  - **Android:** Responsive touch-first Quantos mobile layout with 48px targets, bottom tab bar, installable PWA (`/manifest.webmanifest` + `/icon.svg`), and Kotlin WebView companion starter (`android/`).
  - **Web:** Full Studio served directly from `sakuei serve`.

---

## Quick Start

### Prerequisites
- **Blood** `v0.0.24+` (for building from source)
- **FFmpeg** (`ffmpeg` + `ffprobe`) — H.264/AAC video & audio rendering
- **eSpeak NG** (`espeak-ng`) — optional, enables offline `$0.00` voiceover synthesis
- `curl` & `jq` — used for external stock archives and optional cloud media/TTS APIs

### Build, Test & Run

```bash
blood test && blood check && blood lint
blood build --release -o sakuei

# Generate a branded, voiced showcase MP4 + SRT end-to-end
./sakuei demo --data ./sakuei-data

# Launch Sakuei Studio (Web UI + REST API + HTTP /mcp)
./sakuei serve --port 7842 --data ./sakuei-data
```

---

## Configurable Agentic Control via MCP

Sakuei ships a native **Model Context Protocol (MCP)** JSON-RPC 2.0 server over **both stdio and HTTP**:

- **Stdio:** `sakuei mcp [--policy auto|gated|readonly] [--no-cloud] [--no-destructive] [--data ./sakuei-data]`
- **HTTP:** `POST http://127.0.0.1:7842/mcp`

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

### Guardrails & Policies (`mcp_config` SQLite table)

Editable live from the **MCP Control Center** in the Studio UI, via `PUT /api/mcp/config`, or via CLI flags:

| Setting | Values | Effect |
| --- | --- | --- |
| `policy_mode` | `auto` / `gated` / `readonly` | `auto`: full autonomy · `gated`: requires approved gates before rendering · `readonly`: inspect & search only |
| `allow_cloud_providers` | `true` / `false` | Block paid cloud media/TTS providers when disabled |
| `allow_destructive` | `true` / `false` | Block `sakuei_delete_project` when disabled |
| Defaults | TTS / voice / media / stock | Default providers used when omitted in agent tool calls |

### MCP Tool Registry (20 Tools)

| Tool | Purpose |
| --- | --- |
| `sakuei_health` | Check FFmpeg, eSpeak NG, providers, and active MCP policy |
| `sakuei_get_mcp_config` | Read active MCP policy & provider defaults |
| `sakuei_list_pipelines` | List built-in and custom YAML pipelines |
| `sakuei_list_fonts` | List available system/custom `.ttf`/`.otf` fonts |
| `sakuei_list_projects` | List all projects in SQLite |
| `sakuei_get_project` | Read full project bundle (Brand Kit, gates, shots, costs, renders) |
| `sakuei_create_project` | Create a new project from a brief + YAML pipeline |
| `sakuei_update_project` | Update title, brief, fps, and background music mix |
| `sakuei_delete_project` | Delete a project (guarded by `allow_destructive`) |
| `sakuei_set_brand_kit` | Configure fonts, colors, logo, wordmark, and lower-thirds |
| `sakuei_apply_script` | Parse YAML/Markdown script into scenes with optional auto-voiceover |
| `sakuei_add_shot` | Append a shot with narration, overlay graphic, and lower-third |
| `sakuei_update_shot` | Edit any shot field including overlay style & audio gain |
| `sakuei_reorder_shots` | Reorder shots on the `V1` timeline |
| `sakuei_set_gate` | Approve or hold a pipeline stage gate |
| `sakuei_generate_asset` | Generate visual asset (`local-procedural`, `gemini`, `openai`, `fal`) |
| `sakuei_synthesize_voiceover` | Synthesize shot voiceover (`espeak-ng`, `piper`, `openai`, `gemini`) |
| `sakuei_search_stock` | Search NASA, Wikimedia Commons, or Pexels stock archives |
| `sakuei_import_stock` | Download and attach an archival item to a shot |
| `sakuei_render_project` | Render branded, voiced H.264/AAC MP4 + aligned SRT |

Also exposes 4 MCP **resources** (`sakuei://pipelines`, `sakuei://projects`, `sakuei://mcp-config`, `sakuei://health`) and 2 **prompts** (`script_template`, `direct_branded_explainer`).

---

## CLI Commands

```text
sakuei serve [--port 7842] [--host 127.0.0.1|0.0.0.0] [--data ./sakuei-data]
sakuei mcp [--policy auto|gated|readonly] [--no-cloud] [--no-destructive] [--data ./sakuei-data]
sakuei new "<title>" [--brief "<text>"] [--pipeline explainer] [--data ./sakuei-data]
sakuei script <project_id> <script.yaml|script.md> [--auto-voice] [--provider espeak-ng] [--voice en-us]
sakuei list [--data ./sakuei-data]
sakuei pipelines [--data ./sakuei-data]
sakuei approve <project_id> <stage_key> [--notes "<text>"] [--data ./sakuei-data]
sakuei voice <project_id> [--provider espeak-ng|piper|openai|gemini] [--voice en-us] [--data ./sakuei-data]
sakuei render <project_id> [--strict] [--no-captions] [--data ./sakuei-data]
sakuei demo [--data ./sakuei-data]
```

---

## Architecture

| Module | Responsibility |
| --- | --- |
| [`model.blood`](model.blood) | Structs, Brand Kit, MCP policy, Script scene specs, errors |
| [`pipelines.blood`](pipelines.blood) | Built-in YAML pipelines, validator, sentence-boundary brief planner |
| [`scripts.blood`](scripts.blood) | YAML & Markdown script parser (VO, captions, overlays, lower-thirds) |
| [`store.blood`](store.blood) | Embedded SQLite schema & CRUD (`projects`, `brand_kits`, `mcp_config`, `shots`, `stage_gates`, `cost_entries`, `render_jobs`) |
| [`providers.blood`](providers.blood) | `MediaProvider` effect (`local-procedural`, Gemini, OpenAI, fal via `curl`) |
| [`tts.blood`](tts.blood) | `VoiceProvider` effect (`espeak-ng`, `piper`, OpenAI TTS, Gemini TTS) |
| [`stock.blood`](stock.blood) | `StockProvider` effect (NASA, Wikimedia Commons, Pexels) |
| [`renderer.blood`](renderer.blood) | FFmpeg compositor (custom fonts, screenshots, logos, wordmarks, lower-thirds, VO + ducked music mix, SRT) |
| [`mcp.blood`](mcp.blood) | JSON-RPC 2.0 MCP server (20 tools, 4 resources, 2 prompts, policy guardrails) |
| [`server.blood`](server.blood) | Embedded HTTP REST API, `/mcp`, `/manifest.webmanifest`, 50 MB uploads |
| [`ui_html.blood`](ui_html.blood) | Quantos-styled Studio UI (Desktop, Android PWA, Web) |
| [`main.blood`](main.blood) | Unified CLI, HTTP server, and MCP stdio entrypoint |

---

## Platform Guides

- **Windows:** See [`windows/README.md`](windows/README.md) (`build-windows.ps1`, `launch-sakuei.ps1`)
- **Android:** See [`android/README.md`](android/README.md) (PWA + Kotlin WebView companion)

## License

MIT — © 2026 Atomic 22 Industries / Dave Patrick.
