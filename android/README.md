# Sakuei Studio for Android

Sakuei supports Android in two ways—matching Quantos's local-host + mobile-companion architecture so heavy FFmpeg rendering runs fast on your desktop while you direct, script, brand, and approve cuts from your phone or tablet.

## Option 1 — Zero-Install PWA (Recommended)

1. Start Sakuei on your Windows/Linux/macOS machine with LAN binding:
   ```bash
   sakuei serve --host 0.0.0.0 --port 7842
   ```
   On Windows:
   ```powershell
   .\windows\launch-sakuei.ps1 -LanAccess
   ```
2. On your Android device (same Wi-Fi or Tailscale network), open Chrome and navigate to:
   `http://<desktop-ip>:7842`
3. Tap **⋮ → Install app** (or **Add to Home screen**). Sakuei ships `/manifest.webmanifest` and `/icon.svg` and switches automatically below `960px` to a touch-first Quantos layout with 48px targets and a 5-tab bottom bar (`Stage`, `Gates`, `Shot`, `Brand`, `Script`).

## Option 2 — Android WebView Companion Starter

This folder contains a minimal Kotlin companion shell:
- [`app/src/main/AndroidManifest.xml`](app/src/main/AndroidManifest.xml)
- [`app/src/main/java/com/atomic22/sakuei/MainActivity.kt`](app/src/main/java/com/atomic22/sakuei/MainActivity.kt)

Features:
- Quantos `#252628` system status & navigation bars
- Persistent desktop/Tailscale host switcher (`CHANGE SERVER`)
- Default URL `http://10.0.2.2:7842` for Android Studio Emulator
- Native file chooser (`WebChromeClient.onShowFileChooser`) for uploading logos, wordmarks, screenshots, `.ttf`/`.otf` brand fonts, and voiceover audio directly from Android storage
- Hardware back-button history navigation

## Building the APK

```bash
cd android && gradle assembleDebug   # needs JDK 17+ and Android SDK 34 (set sdk.dir in local.properties)
```
CI builds it on every push (`.github/workflows/release.yml`, artifact `sakuei-android`).
