<div align="center">

<br />

<img src="Logo.png" alt="FAZA Player Logo" width="116" />

<h1>FAZA Player</h1>

<p>
  <strong>Local-first Video, FAZA Ai (BYOK), Open-Source Music, Vault &amp; Smart Utilities for Android</strong><br />
  <sub>Animated Iridescent Cloud FAZA Ai &nbsp;·&nbsp; Audius Open Music &amp; 10-Band EQ &nbsp;·&nbsp; FAZA EMI &amp; GPRS &nbsp;·&nbsp; Zero Firebase &nbsp;·&nbsp; Zero Ads</sub>
</p>

<br />

<p>
  <a href="https://github.com/GOOININDIA/FAZA-Player/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-v1.0.0-D92662?style=for-the-badge&logo=android&logoColor=white" alt="Download v1.0.0 APK" />
  </a>
  <a href="https://gooinindia.github.io/FAZA-Player/">
    <img src="https://img.shields.io/badge/Privacy_Policy-Local--First-059669?style=for-the-badge&logo=shield&logoColor=white" alt="Privacy Policy" />
  </a>
  <a href="SECURITY.md">
    <img src="https://img.shields.io/badge/Security-SECURITY.md-2563EB?style=for-the-badge&logo=github&logoColor=white" alt="Security Policy" />
  </a>
  <a href="https://buymeacoffee.com/FGa6Tc98UN">
    <img src="https://img.shields.io/badge/Support-Buy_Me_a_Coffee-181B20?style=for-the-badge&logo=buymeacoffee&logoColor=FFDD00" alt="Buy Me a Coffee" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Version-v1.0.0_•_Build_100-D92662?style=flat-square" alt="Version v1.0.0 Build 100" />
  <img src="https://img.shields.io/badge/Android-7.0%2B_(API_24%2B)-181B20?style=flat-square&logo=android&logoColor=3DDC84" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Target_SDK-36-181B20?style=flat-square&logo=android&logoColor=3DDC84" alt="Target SDK 36" />
  <img src="https://img.shields.io/badge/Kotlin_%26_Compose-Material_3-181B20?style=flat-square&logo=kotlin&logoColor=7F52FF" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Firebase-None-059669?style=flat-square" alt="Zero Firebase" />
  <img src="https://img.shields.io/badge/Debug_Logs-Stripped-059669?style=flat-square" alt="Zero Debug Logs" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-2563EB?style=flat-square" alt="Apache License 2.0" />
</p>

<br />

<p>
  <a href="#preview">Preview</a> &nbsp;·&nbsp;
  <a href="#whats-new-in-v100">What's New</a> &nbsp;·&nbsp;
  <a href="#feature-suite">Feature Suite</a> &nbsp;·&nbsp;
  <a href="#playing-ui--gestures">Playing UI &amp; Gestures</a> &nbsp;·&nbsp;
  <a href="#installation">Installation</a> &nbsp;·&nbsp;
  <a href="#privacy-security--license">Privacy &amp; Security</a> &nbsp;·&nbsp;
  <a href="#support--contact">Contact</a>
</p>

</div>

---

<table>
  <tr>
    <td align="center" width="25%">
      <br />
      <strong>FAZA Ai (BYOK)</strong><br />
      <sub>Animated iridescent cloud emblem, ChatGPT / Gemini / Claude / Custom API &amp; AES-256 local vault</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>Cinema Video Player</strong><br />
      <sub>Media3 + FFmpeg, HW+/SW decoding, 100%–300% Pinch Zoom &amp; Tap-to-Hide Playing UI</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>Music, EMI &amp; GPRS</strong><br />
      <sub>Audius Open Music, LRCLIB Lyrics, 10-Band EQ, EMI PDF Suite &amp; GPS Map Camera</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>Vault, Browser &amp; Privacy</strong><br />
      <sub>AES-256 Private Vault, Zero Firebase, Zero Debug Logs, DOB Wishes &amp; Local Backup</sub>
      <br /><br />
    </td>
  </tr>
</table>

---

## Preview

<div align="center">
  <table>
    <tr>
      <td align="center"><img src="01_preview.jpg" alt="FAZA Player Preview 1" width="196" /></td>
      <td align="center"><img src="02_preview.jpg" alt="FAZA Player Preview 2" width="196" /></td>
      <td align="center"><img src="03_preview.jpg" alt="FAZA Player Preview 3" width="196" /></td>
      <td align="center"><img src="04_preview.jpg" alt="FAZA Player Preview 4" width="196" /></td>
    </tr>
  </table>
</div>

---

## What's New in `v1.0.0`

> [!NOTE]
> Full changelog for **`v1.9 (BETA)` → `v1.0.0`** (`January 1, 2027`, `versionCode 100`). Also available inside the app with full untruncated text at **Setting → About & Update → What's New**.

| Feature / Fix | Summary |
| :--- | :--- |
| **FAZA Ai Assistant in Work Tab (BYOK)** | Added **FAZA Ai** with an animated **iridescent cloud emblem** inside the **Work** tab. Connect your own **ChatGPT (OpenAI)**, **Gemini (Google)**, **Claude (Anthropic)**, or **Custom OpenAI-compatible** API key encrypted locally on-device with **Android Keystore AES-256-GCM**. Features SSE streaming chat, capability modes, local Room history, stop/retry/copy controls, and full-screen studio view. |
| **Redesigned What's New & Update Popups** | Redesigned both the **What's New** section and the **New Update Available** popup with the animated iridescent cloud emblem header, **full untruncated scrollable release notes**, version/date/APK metadata chips, live in-app download progress states, and `>= 48.dp` accessible action buttons. |
| **Firebase Removed & Clean Release Build** | Completely removed Firebase SDKs, App Check, and Google Services configuration. Stripped runtime `android.util.Log` calls across the app, added R8 `-assumenosideeffects` log stripping in `proguard-rules.pro`, and hardened `.gitignore` to exclude all `.env*`, keystores, and credentials from GitHub pushes. |
| **Profile List Stats & UI/Contrast Fixes** | Updated the **Profile (Me)** tab to show **Play Time**, **Watched**, and **Folders** clearly in a clean list layout. Fixed text wrapping, light-mode contrast and option borders, refined the launch intro palette, streamlined Home & Profile top bars, and fixed the duplicate `"vv"` version prefix in Settings. |
| **Open-Source Music (Audius) & LRCLIB** | Stream trending tracks, playlists, artists, and search results via the keyless public **Audius REST API v1** with synced **LRCLIB** lyrics, 10-band Audio Equalizer, ExoPlayer redirect support, and persistent mini-player with Clear (`X`). |
| **FAZA EMI & FAZA GPRS** | **Standard EMI**, **IRR Rate EMI**, and **Flat / Reducing Balance** calculators with `₹` formatting, amortization schedules, and PDF export — plus **FAZA GPRS** GPS Map Camera with templates, Map Explorer, and pausable location history. |
| **Profile Setting, DOB Limit & Birthday Wishes** | Edit Name & DOB (permanent 5-change limit), export/restore `SHA-256`-verified local JSON backups (`faza_profile_backup.json`), and enjoy yearly Material 3 birthday celebration overlays with zero app servers. |
| **Updated Guides & Documentation (`v1.0.0`)** | Updated the in-app **Application Guide**, interactive **Playing UI Guide**, redesigned **README.md**, **Privacy Policy (`index.html`)**, and **SECURITY.md** for **`v1.0.0` (Build `100`)**. |

---

## Feature Suite

<table>
  <tr>
    <td valign="top" width="50%">
      <h3>FAZA Ai — Iridescent Cloud (BYOK)</h3>
      <ul>
        <li><strong>Multi-Provider Bring Your Own Key:</strong> Choose <strong>ChatGPT (OpenAI)</strong>, <strong>Gemini (Google)</strong>, <strong>Claude (Anthropic)</strong>, or any <strong>Custom OpenAI-compatible</strong> endpoint.</li>
        <li><strong>Local AES-256-GCM Key Vault:</strong> Keys are encrypted on-device with <strong>Android Keystore</strong> and shown only masked — sent directly to your chosen provider over HTTPS.</li>
        <li><strong>Streaming Studio UI:</strong> Animated iridescent cloud emblem, real-time SSE streaming, capability modes, stop/retry/copy, local Room history, and full-screen view.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Cinema Video Player</h3>
      <ul>
        <li><strong>HW+ / SW Decoding &amp; Fallback:</strong> Switch between <code>Auto</code>, <code>HW+</code>, and <code>SW</code> with FFmpeg audio decoding, tunneled playback, and frame-rate matching.</li>
        <li><strong>Playing UI Studio:</strong> Transparent top bar (<code>Show More / Less</code>), optional <strong>Tap-to-Hide Playing UI</strong> &amp; landscape overlays, Aspect Mode, Screen Lock, Rotate, and draggable PiP.</li>
        <li><strong>Smart Library &amp; Audio:</strong> Quick Folder Search, pinned SAF folders, <code>NEW</code> badges, floating <strong>Continue Playing</strong>, 5s <strong>Restart</strong> pill, 5-band Video EQ, optional <code>200%</code> Extra Volume, multi-audio &amp; external subtitles.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td valign="top" width="50%">
      <h3>FAZA Music, EMI &amp; GPRS</h3>
      <ul>
        <li><strong>Offline &amp; Audius Online Music:</strong> Browse local music (<code>Home</code>, <code>Album</code>, <code>Artist</code>, <code>Folder</code>) or stream via keyless public <strong>Audius REST API v1</strong> with synced <strong>LRCLIB</strong> lyrics.</li>
        <li><strong>10-Band Audio Equalizer:</strong> <code>31 Hz–16 kHz</code> sliders, 12 presets, Bass Boost, 3D Surround, Preamp (<code>-12 to +12 dB</code>), ExoPlayer Stereo Balance, and mini-player Clear (<code>X</code>).</li>
        <li><strong>FAZA EMI &amp; FAZA GPRS:</strong> Standard, IRR, and Flat/Reducing EMI calculators with PDF export, plus GPS Map Camera with live coordinate stamps, Map Explorer &amp; pausable history.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Vault, Browser, Profile &amp; Tools</h3>
      <ul>
        <li><strong>AES-256-GCM Private Vault:</strong> 512 KB chunked encryption via Android Keystore, salted PBKDF2 PIN/recovery hashes, refreshed PIN UI, biometrics &amp; 24h lockout (excluded from backups).</li>
        <li><strong>Profile, List Stats &amp; Wishes:</strong> Clean list view for <strong>Play Time</strong>, <strong>Watched</strong> &amp; <strong>Folders</strong>, <strong>FAZA CRAZY</strong> emojis, 5-change DOB limit, local <code>SHA-256</code> JSON backup &amp; yearly birthday overlay.</li>
        <li><strong>Browser, Doc &amp; Utilities:</strong> Optional default <strong>FAZA Browser</strong> with ad/tracker blocking &amp; Safe Mode, <strong>FAZA Doc</strong> offline scanner, <strong>Status Saver</strong>, <strong>Photo Resize</strong>, Multi-Calendar, Calculators &amp; Widgets.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Playing UI & Gestures

| Gesture | Zone | Action |
| :--- | :---: | :--- |
| **Swipe Up / Down** | Left Half | Smooth screen brightness (`0%–100%`) |
| **Swipe Up / Down** | Right Half | Volume control (up to **200%** boost when Extra Volume is enabled) |
| **Swipe Left / Right** | Full Screen | Precision timeline scrubbing with live timestamp & delta preview |
| **Single Tap** | Full Screen | Show or hide Playing UI *(supports optional **Tap-to-Hide Playing UI** &amp; landscape overlay toggle)* |
| **Double-Tap** | Left / Right Third | Stackable `-10s` / `+10s` seek |
| **Double-Tap** | Center Third | Play / Pause *(resets zoom when zoomed in)* |
| **Tap &amp; Swipe** | Full Screen | Live playback speed adjustment (`0.5×` – `5.0×`) |
| **Long-Press / Swipe** | Full Screen | Instant `2×` speed while held; drag to fine-tune `0.5×` – `5.0×` |
| **Pinch In / Out** | Full Screen | Smooth focal-point zoom (`100%` – `300%`) &amp; pan with live `%` HUD |

> [!TIP]
> Practice every gesture interactively inside **Setting → Player UI & Break Studio → Controls → Interactive Gesture Guide**.
> Use **Show More / Show Less** in the Playing UI top bar for quick access to **Aspect Mode**, **PiP**, **Rotate**, **Screen Lock**, **Subtitles (CC)**, **Audio Tracks**, and **5-band Video Equalizer**. Resume anytime from `00:00:00` with the **5s Restart** pill.

---

## Installation

1. Download **`FAZA-Player-v1.0.0.apk`** from [GitHub Releases](https://github.com/GOOININDIA/FAZA-Player/releases/latest).
2. Open **Downloads**, tap the APK, choose **Package installer** (enable **Allow from this source** if prompted), and tap **Install**.
3. If Play Protect displays *"App scan recommended"* for the direct GitHub APK, tap **More details** → **Install without scanning** (or choose **Scan app** first).
4. Tap **Open**, enjoy the Launch Intro, grant local media access, and explore FAZA Player `v1.0.0`.

<div align="center">
  <table>
    <tr>
      <td align="center" width="25%">
        <sub><strong>Confirm Install</strong></sub><br /><br />
        <img src="02_installationguide.jpg" alt="Confirm installation prompt" width="180" />
      </td>
      <td align="center" width="25%">
        <sub><strong>Play Protect Details</strong></sub><br /><br />
        <img src="03_installationguide.jpg" alt="Tap More details" width="180" />
      </td>
      <td align="center" width="25%">
        <sub><strong>Proceed Safely</strong></sub><br /><br />
        <img src="04_installationguide.jpg" alt="Tap Install without scanning" width="180" />
      </td>
      <td align="center" width="25%">
        <sub><strong>Open App</strong></sub><br /><br />
        <img src="05_installationguide.jpg" alt="Tap Open" width="180" />
      </td>
    </tr>
  </table>
</div>

---

## Privacy, Security & License

| Area | Details |
| :--- | :--- |
| **Zero Firebase & Clean Release** | Zero Firebase SDKs, zero App Check tokens, zero runtime debug logging (`Log.*` removed + R8 `-assumenosideeffects` stripping), and all `.env*` / keystores / credentials excluded via `.gitignore`. |
| **Local-First & BYOK AI Privacy** | Media, **FAZA EMI**, **FAZA Doc**, resized photos, playlists, browser data, **Name & DOB** (`SHA-256` local JSON backup), and **Private Vault** (`AES-256-GCM`, excluded from backups) stay on-device. **FAZA Ai** keys are AES-256-GCM encrypted in Android Keystore and sent directly only to your chosen provider. |
| **Online Privacy Policy** | [gooinindia.github.io/FAZA-Player](https://gooinindia.github.io/FAZA-Player/) (`index.html`) · In-app: **Setting → About & Update → Privacy & Policy** |
| **Vulnerability Reporting** | [SECURITY.md](SECURITY.md) — email [heyrajbir.me@gmail.com](mailto:heyrajbir.me@gmail.com) privately |
| **License** | [Apache License, Version 2.0](LICENSE) · © 2027 **Gooin India Pvt. Ltd. / Mr. Rajbir Singh** |

---

## Support & Contact

<div align="center">

<p>
  <a href="https://gooinindia.github.io/Gooin-India-Pvt.-Ltd.-/">
    <img src="https://img.shields.io/badge/Website-Gooin_India_Pvt._Ltd.-181B20?style=for-the-badge&logo=googlechrome&logoColor=white" alt="Official Website" />
  </a>
  <a href="mailto:heyrajbir.me@gmail.com">
    <img src="https://img.shields.io/badge/Email-heyrajbir.me%40gmail.com-181B20?style=for-the-badge&logo=gmail&logoColor=EA4335" alt="Gmail" />
  </a>
  <a href="https://github.com/GOOININDIA/FAZA-Player">
    <img src="https://img.shields.io/badge/GitHub-GOOININDIA-181B20?style=for-the-badge&logo=github&logoColor=white" alt="GitHub" />
  </a>
  <a href="https://t.me/fazaplayer">
    <img src="https://img.shields.io/badge/Telegram-@fazaplayer-181B20?style=for-the-badge&logo=telegram&logoColor=26A5E4" alt="Telegram" />
  </a>
</p>

<p>
  <a href="https://www.instagram.com/heyrajbir_?bqrl=cTVuYXdqc2lpenVz">
    <img src="https://img.shields.io/badge/Instagram-@heyrajbir__-181B20?style=for-the-badge&logo=instagram&logoColor=E4405F" alt="Instagram" />
  </a>
  <a href="https://www.facebook.com/share/1Dh3nV7AC8/">
    <img src="https://img.shields.io/badge/Facebook-Follow-181B20?style=for-the-badge&logo=facebook&logoColor=1877F2" alt="Facebook" />
  </a>
  <a href="https://buymeacoffee.com/FGa6Tc98UN">
    <img src="https://img.shields.io/badge/Buy_Me_a_Coffee-Support_Dev-FFDD00?style=for-the-badge&logo=buymeacoffee&logoColor=181B20" alt="Buy Me a Coffee" />
  </a>
</p>

<br />

<p>
  <strong>Made in India</strong><br />
  <sub>Crafted by <strong>Mr. Rajbir Singh</strong> &nbsp;·&nbsp; <a href="https://gooinindia.github.io/Gooin-India-Pvt.-Ltd.-/"><strong>Gooin India Pvt. Ltd.</strong></a> &nbsp;·&nbsp; <a href="LICENSE">Apache License 2.0</a></sub>
</p>

</div>
