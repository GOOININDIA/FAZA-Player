<div align="center">

<br />

<img src="Logo.png" alt="FAZA Player Logo" width="112" />

<h1>FAZA Player</h1>

<p>
  <strong>Privacy-first local video, music, photo editing, document &amp; utility suite for Android</strong><br />
  <sub>WhatsApp &amp; Business Status Saver &nbsp;·&nbsp; FAZA Editor &nbsp;·&nbsp; FAZA Doc &nbsp;·&nbsp; FAZA Train &nbsp;·&nbsp; AES-256 Private Vault &nbsp;·&nbsp; Material You Expressive</sub>
</p>

<br />

<p>
  <a href="https://github.com/GOOININDIA/FAZA-Player/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-v1.7_(BETA)-D92662?style=for-the-badge&logo=android&logoColor=white" alt="Download v1.7 BETA APK" />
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
  <img src="https://img.shields.io/badge/Android-7.0%2B_(API_24%2B)-181B20?style=flat-square&logo=android&logoColor=3DDC84" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Target_SDK-36-181B20?style=flat-square&logo=android&logoColor=3DDC84" alt="Target SDK 36" />
  <img src="https://img.shields.io/badge/Stack-Kotlin_%26_Jetpack_Compose-181B20?style=flat-square&logo=kotlin&logoColor=7F52FF" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Engine-Media3_ExoPlayer_%2B_FFmpeg-181B20?style=flat-square" alt="Media3 ExoPlayer + FFmpeg" />
  <img src="https://img.shields.io/badge/Ads_%26_Trackers-Zero-059669?style=flat-square" alt="Zero Ads & Tracking" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-2563EB?style=flat-square" alt="Apache License 2.0" />
</p>

<br />

<p>
  <a href="#preview">Preview</a> &nbsp;·&nbsp;
  <a href="#whats-new-in-v17-beta">What's New</a> &nbsp;·&nbsp;
  <a href="#features">Features</a> &nbsp;·&nbsp;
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
      <strong>Video &amp; Music</strong><br />
      <sub>Media3 + FFmpeg, 100%–300% Pinch Zoom, Tap-to-Hide Playing UI &amp; 5-band EQ</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>Photos, Editor &amp; Doc</strong><br />
      <sub>FAZA Editor, Resize Studio (px &amp; KB/MB), Status Saver (WA &amp; Business) &amp; FAZA Doc</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>Vault &amp; Smart Tools</strong><br />
      <sub>AES-256-GCM Private Vault, FAZA Train, Online Calendar Sync &amp; Calculators</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>Material You UI</strong><br />
      <sub>Responsive two-line descriptions, clean FAZA CRAZY Emoji Profile &amp; Launch Intro</sub>
      <br /><br />
    </td>
  </tr>
</table>

---

## Preview

<div align="center">
  <table>
    <tr>
      <td align="center"><img src="01_preview.jpg" alt="FAZA Player Screen 1" width="196" /></td>
      <td align="center"><img src="02_preview.jpg" alt="FAZA Player Screen 2" width="196" /></td>
      <td align="center"><img src="03_preview.jpg" alt="FAZA Player Screen 3" width="196" /></td>
      <td align="center"><img src="04_preview.jpg" alt="FAZA Player Screen 4" width="196" /></td>
    </tr>
  </table>
</div>

---

## What's New in `v1.7 (BETA)`

> [!NOTE]
> Release changelog for **`v1.6 (BETA)` → `v1.7 (BETA)`** (`December 20, 2026`). Also viewable in-app under **Setting → About & Update → What's New**.

| Area | Highlights |
| :--- | :--- |
| **Status Saver (WA & Business)** | Added a persisted **Status Source** radio selector to switch between **WhatsApp** and **WhatsApp Business** anytime with separate SAF `.Statuses` folder permissions, automatic refresh on return, duplicate-free sorting, and preserved saved statuses. |
| **FAZA Editor** | New offline photo editing studio with non-destructive adjustments, creative filters, auto enhance, undo/redo, before/after compare, and scoped `FileProvider` sharing. |
| **FAZA Train** | New Indian Railways lookup utility to search trains by number or between stations, view route stops, save favorites offline, toggle alerts, and monitor live/offline status. |
| **Profile Cleanup** | Removed **Choose Photo** from the Profile tab card (keeping it inside the **Material You Emoji** sheet) and removed the clipped corner badge overlapping the avatar. |
| **Responsive Text & Descriptions** | Updated description text across screens to clear, responsive two-line layouts without overlapping buttons or icons. |
| **Coroutine & Sync Stability** | Fixed stuck calendar sync states and ensured proper coroutine `CancellationException` propagation across update, train, and calendar repositories. |
| **Localization & Lint Quality** | Added missing Hindi & Bangla Status Saver translations, fixed widget layout/font/baseline warnings, resolved deprecated icon and safe-call warnings — reaching **0 Android Lint errors**. |
| **Updated Guides & Security Docs** | Refreshed **Application Guide**, interactive **Playing UI Guide**, **README**, **Privacy Policy (`index.html`)**, and **SECURITY.md** for `v1.7 (BETA)`. |

---

## Features

<table>
  <tr>
    <td valign="top" width="50%">
      <h3>Cinema Video Player</h3>
      <ul>
        <li><strong>HW+ / SW Decoding &amp; Fallback:</strong> Switch between <code>Auto</code>, <code>HW+</code>, and <code>SW</code> with FFmpeg audio decoding, tunneled playback, and frame-rate matching.</li>
        <li><strong>Playing UI Studio:</strong> Transparent top bar (<code>Show More / Less</code>), optional <strong>Tap-to-Hide Playing UI</strong> &amp; landscape overlays, Aspect Mode, Screen Lock, Rotate, and draggable PiP.</li>
        <li><strong>Smart Library:</strong> Quick Folder Search, pinned SAF folders, configurable <code>NEW</code> period badges, floating <strong>Continue Playing</strong> button, and 5-second <strong>Restart</strong> pill.</li>
        <li><strong>Audio &amp; Subtitles:</strong> 5-band Equalizer, Bass Boost, optional <code>200%</code> Extra Volume, multi-audio track switching, and external <code>.srt / .vtt / .ass</code> subtitles.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Photos, Editor, Doc &amp; Status Saver</h3>
      <ul>
        <li><strong>FAZA Editor:</strong> Offline editing workspace with adjustments, filters, Auto Enhance, Undo/Redo, Compare view, and high-quality local export/share.</li>
        <li><strong>Photo Resize Studio:</strong> Resize JPG/PNG/WebP by custom <code>W×H</code> pixels, <code>480p–4K</code> presets, <code>25%–200%</code> scale, or <strong>Custom Target File Size (<code>KB/MB</code>)</strong>.</li>
        <li><strong>Status Saver (WA &amp; Business):</strong> Scoped SAF access to WhatsApp and WhatsApp Business <code>.Statuses</code> folders independently, deduplicated newest-first sorting, preview, save, and share.</li>
        <li><strong>FAZA Doc:</strong> Offline multi-page document scanner with Camera/Photo Picker capture, corner crop, filters, PDF compression, folders, and PDF/JPG export.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td valign="top" width="50%">
      <h3>Private Vault &amp; Personalization</h3>
      <ul>
        <li><strong>AES-256-GCM Private Vault:</strong> 512 KB chunked encryption using Android Keystore master keys, salted PBKDF2 PIN/recovery hashes, randomized keypad, biometric unlock, and 24h brute-force lockout.</li>
        <li><strong>Clean Me Tab &amp; FAZA CRAZY Emojis:</strong> 16 geometric Material You vector emoji avatars and 5 tonal palettes, with optional Photo Picker selection inside the Material You Emoji sheet.</li>
        <li><strong>Material You Themes:</strong> Light, Dark, System Default, Android 12+ Dynamic Color, 8 accent presets, HSV Color Studio, Launch Intro, and scalloped Emoji Scan loading UI.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Offline Music, Train &amp; Utilities</h3>
      <ul>
        <li><strong>Offline Music Player:</strong> Songs, Albums, Folders, Playlists &amp; Recent with Quick Search, 5-band Music EQ, Bass Boost, Crossfade (<code>0–12s</code>), Skip Silence, Sleep Timer, 5s Restart, and Home Widget.</li>
        <li><strong>FAZA Train:</strong> Search by train number/name or station pair (with swap), inspect routes, keep favorites offline, and enable optional alerts when live API keys are configured.</li>
        <li><strong>Calendar &amp; Calculators:</strong> Multi-Calendar (English/Bangla with optional online holiday sync &amp; offline fallback), Normal, EMI (with IRR), GST, and Age calculators + Home Widget.</li>
        <li><strong>GitHub Updates:</strong> Automatic read-only GitHub Release checks and in-app APK download via Android <code>DownloadManager</code>.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Playing UI & Gestures

| Gesture | Active Zone | Action |
| :--- | :---: | :--- |
| **Swipe Up / Down** | Left Half | Smooth screen brightness (`0%–100%`) |
| **Swipe Up / Down** | Right Half | Volume control (up to **200%** boost when Extra Volume is enabled) |
| **Swipe Left / Right** | Full Screen | Precision timeline scrubbing with live time preview |
| **Single Tap** | Full Screen | Reveal or hide Playing UI *(optional **Tap to Hide** &amp; landscape overlay toggle in Player Studio)* |
| **Double-Tap** | Left / Right Third | Stackable `-10s` / `+10s` seek |
| **Double-Tap** | Center Third | Toggle Play / Pause *(resets zoom when zoomed in)* |
| **Tap &amp; Swipe** | Full Screen | Live playback speed adjustment (`0.5×` – `5.0×`) |
| **Long-Press / Swipe** | Full Screen | Instant `2×` speed while held; drag to fine-tune `0.5×` – `5.0×` |
| **Pinch In / Out** | Full Screen | Smooth focal-point zoom (`100%` – `300%`) &amp; pan with live `%` HUD |

> [!TIP]
> Practice every gesture interactively inside **Setting → Player UI & Break Studio → Controls → Interactive Gesture Guide**.
> Use **Show More / Show Less** in the transparent Playing UI top bar for quick access to **Aspect Mode**, **PiP**, **Rotate**, **Screen Lock**, **Subtitles (CC)**, **Audio Tracks**, and **Equalizer**.

---

## Installation

1. Download **`FAZA-Player-v1.7-BETA.apk`** from [GitHub Releases](https://github.com/GOOININDIA/FAZA-Player/releases/latest).
2. Open **Downloads**, tap the APK, select **Package installer** (enable **Allow from this source** if prompted), and tap **Install**.
3. If Play Protect displays *"App scan recommended"* for the direct GitHub APK, tap **More details** → **Install without scanning** (or choose **Scan app** first).
4. Tap **Open**, enjoy the Launch Intro, grant local media access, and explore FAZA Player.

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
| **Local-First Architecture** | Media libraries, edits, resized images, document scans, Private Vault (`AES-256-GCM`), playlists, and profile stay strictly on-device with zero ads and zero tracking SDKs. |
| **Scoped Permissions & Secrets** | Uses SAF + Photo Picker wherever possible, `<queries>` only for `com.whatsapp` and `com.whatsapp.w4b` detection, and keeps build secrets out of source control via `.env` / Secrets Gradle Plugin. |
| **Online Privacy Policy** | [gooinindia.github.io/FAZA-Player](https://gooinindia.github.io/FAZA-Player/) (`index.html`) · In-app: **Setting → About & Update → Privacy & Policy** |
| **Vulnerability Reporting** | [SECURITY.md](SECURITY.md) — email [heyrajbir.me@gmail.com](mailto:heyrajbir.me@gmail.com) privately |
| **License** | [Apache License, Version 2.0](LICENSE) · © 2026 **Gooin India Pvt. Ltd. / Mr. Rajbir Singh** |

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
