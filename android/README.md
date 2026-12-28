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

## Option 2 — Native Android WebView Companion APK (`v0.6.0`)

This folder contains the Kotlin companion app:
- [`app/src/main/AndroidManifest.xml`](app/src/main/AndroidManifest.xml)
- [`app/src/main/java/com/atomic22/sakuei/MainActivity.kt`](app/src/main/java/com/atomic22/sakuei/MainActivity.kt)
- Adaptive Quantos launcher icon (`res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, plus API 24–25 fallback)

Features:
- Quantos `#252628` system status & navigation bars and adaptive Material You / monochrome launcher icon
- **LAN Auto-Discovery (`DISCOVER LAN`)** via Android `NsdManager` / mDNS (`_sakuei._tcp.` and `_http._tcp.`), pairing automatically with `sakuei serve --host 0.0.0.0` (`--mdns`)
- Persistent desktop/Tailscale host switcher (`CHANGE SERVER`) with live connected-host indicator
- Default URL `http://10.0.2.2:7842` for Android Studio Emulator
- Native file chooser (`WebChromeClient.onShowFileChooser`) for uploading logos, wordmarks, screenshots, `.ttf`/`.otf` brand fonts, SFX clips, and voiceover audio directly from Android storage
- Proportional mobile preview overlay scaling (`<= 960px`)
- Hardware back-button history navigation

## Building & Testing the APK

```bash
cd android
gradle testDebugUnitTest assembleDebug assembleRelease
```

Requires JDK 17+ and Android SDK 34 (set `sdk.dir` in `local.properties` or `ANDROID_HOME`).

### Signed Release Builds

Provide a keystore via environment variables (locally or as GitHub Actions Secrets) to produce a signed `app-release.apk` instead of `app-release-unsigned.apk`:

```bash
keytool -genkeypair -v -keystore sakuei-release.jks -alias sakuei -keyalg RSA -keysize 2048 -validity 10000

export ANDROID_KEYSTORE_PATH="$PWD/sakuei-release.jks"
export ANDROID_KEYSTORE_PASSWORD="your-store-password"
export ANDROID_KEY_ALIAS="sakuei"
export ANDROID_KEY_PASSWORD="your-key-password"
gradle -p android assembleRelease
```

In GitHub Actions (`.github/workflows/release.yml`), set secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` to automatically sign release APKs published to GitHub Releases on `v*` tags.
