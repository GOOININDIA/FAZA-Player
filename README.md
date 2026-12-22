<div align="center">

<br />

<img src="Logo.png" alt="FAZA Player Logo" width="116" />

<h1>FAZA Player</h1>

<p>
  <strong>Privacy-first Cinema Video, Music, Browser, Document &amp; Utility Suite for Android</strong><br />
  <sub>10-Band EQ &amp; Open Stream Music &nbsp;·&nbsp; Optional Default Browser &nbsp;·&nbsp; AES-256 Private Vault &nbsp;·&nbsp; Material You Expressive</sub>
</p>

<br />

<p>
  <a href="https://github.com/GOOININDIA/FAZA-Player/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-v1.8_(BETA)-D92662?style=for-the-badge&logo=android&logoColor=white" alt="Download v1.8 BETA APK" />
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
  <img src="https://img.shields.io/badge/Version-v1.8_(BETA)_•_Build_92-D92662?style=flat-square" alt="Version v1.8 BETA Build 92" />
  <img src="https://img.shields.io/badge/Android-7.0%2B_(API_24%2B)-181B20?style=flat-square&logo=android&logoColor=3DDC84" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Target_SDK-36-181B20?style=flat-square&logo=android&logoColor=3DDC84" alt="Target SDK 36" />
  <img src="https://img.shields.io/badge/Kotlin_%26_Compose-Material_3-181B20?style=flat-square&logo=kotlin&logoColor=7F52FF" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Media3_ExoPlayer_%2B_FFmpeg-Ready-181B20?style=flat-square" alt="Media3 ExoPlayer + FFmpeg" />
  <img src="https://img.shields.io/badge/Ads_%26_Trackers-Zero-059669?style=flat-square" alt="Zero Ads & Tracking" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-2563EB?style=flat-square" alt="Apache License 2.0" />
</p>

<br />

<p>
  <a href="#preview">Preview</a> &nbsp;·&nbsp;
  <a href="#whats-new-in-v18-beta">What's New</a> &nbsp;·&nbsp;
  <a href="#core-suite">Core Suite</a> &nbsp;·&nbsp;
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
      <strong>Cinema Video</strong><br />
      <sub>Media3 + FFmpeg, HW+/SW decoding, 100%–300% Pinch Zoom &amp; Tap-to-Hide Playing UI</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>FAZA Music &amp; 10-Band EQ</strong><br />
      <sub>Offline &amp; Open Stream, Safe Mode, Mini-Player (X), 12 Presets, Preamp &amp; Balance</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>FAZA Browser</strong><br />
      <sub>Optional Default Browser (<code>ROLE_BROWSER</code>), Ad/Tracker Block &amp; Safe WebView</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>Vault, Doc &amp; Tools</strong><br />
      <sub>AES-256-GCM Vault, WA &amp; Business Status Saver, FAZA Doc, Resize Studio &amp; Widgets</sub>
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

## What's New in `v1.8 (BETA)`

> [!NOTE]
> Release changelog for **`v1.7 (BETA)` → `v1.8 (BETA)`** (`December 22, 2026`, `versionCode 92`). Also viewable inside the app under **Setting → About & Update → What's New**.

| Area | What Changed |
| :--- | :--- |
| **FAZA Browser (Optional Default Browser)** | Added **Default Browser** settings with **Use FAZA Browser** / **Use Other Browser** preferences, live status refreshed on resume, safe `http`/`https` intent filters on `MainActivity`, and Android's official system picker (`ROLE_BROWSER`) — never forced without your permission. |
| **FAZA Music 10-Band Audio Equalizer** | Added a full **10-band EQ** (`31 Hz–16 kHz`, `-12 dB` to `+12 dB`) with **12 selectable presets** (auto-switching to `Custom` on manual change), **Bass Boost**, **Virtualizer / 3D Surround**, **Preamp** (`-12 dB` to `+12 dB`), **Left/Right Stereo Balance**, Enable/Disable toggle, and Reset button. |
| **Online Open Stream & YouTube Music Safe Mode** | Defaults online music discovery to native ExoPlayer **Open Stream** playback and adds automatic **YouTube Music Safe Mode** on devices without hardware GPU render nodes, with one-tap options to switch back to Open Stream or launch the official YouTube Music app. |
| **Mini-Player Clear (`X`) Button** | Added a clean dismiss (`X`) button with fade-out animation to the music mini-player bar to stop playback and reset mini-player state immediately without deleting songs. |
| **Chromium WebView Stability Fixes** | Upgraded DRI render-node (`/dev/dri/renderD128`) & emulator detection, added software compositing fallback, deferred `loadUrl`, replaced bound renderer priority, and strengthened `onRenderProcessGone` recovery to eliminate renderer crashes. |
| **Updated Guides & Documentation** | Updated the in-app **Application Guide**, interactive **Playing UI Guide**, redesigned **README.md**, **Privacy Policy (`index.html`)**, and **SECURITY.md** for `v1.8 (BETA)`. |

---

## Core Suite

<table>
  <tr>
    <td valign="top" width="50%">
      <h3>Cinema Video Player</h3>
      <ul>
        <li><strong>HW+ / SW Decoding &amp; Fallback:</strong> Switch between <code>Auto</code>, <code>HW+</code>, and <code>SW</code> with FFmpeg audio decoding, tunneled playback, and frame-rate matching.</li>
        <li><strong>Playing UI Studio:</strong> Transparent top bar (<code>Show More / Less</code>), optional <strong>Tap-to-Hide Playing UI</strong> &amp; landscape overlays, Aspect Mode, Screen Lock, Rotate, and draggable PiP.</li>
        <li><strong>Smart Library:</strong> Quick Folder Search, pinned SAF folders, configurable <code>NEW</code> period badges, floating <strong>Continue Playing</strong> button, and 5-second <strong>Restart</strong> pill.</li>
        <li><strong>Audio &amp; Subtitles:</strong> 5-band Video Equalizer, Bass Boost, optional <code>200%</code> Extra Volume, multi-audio track switching, and external <code>.srt / .vtt / .ass</code> subtitles.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>FAZA Music &amp; 10-Band EQ</h3>
      <ul>
        <li><strong>Offline &amp; Online Discovery:</strong> Browse Offline Music (<code>Home</code>, <code>Album</code>, <code>Artist</code>, <code>Folder</code>) or Online Music using native ExoPlayer <strong>Open Stream</strong> by default.</li>
        <li><strong>Optional YouTube Music WebView:</strong> Includes automatic <strong>Safe Mode</strong> fallback on no-GPU/headless devices and a shortcut to the official YouTube Music app.</li>
        <li><strong>Pro 10-Band Equalizer:</strong> <code>31 Hz–16 kHz</code> vertical sliders, 12 presets, Bass Boost, 3D Surround, Preamp, and ExoPlayer Stereo Balance (L/R) across Offline &amp; Open Stream playback.</li>
        <li><strong>Seamless Controls:</strong> Persistent mini-player with clear (<code>X</code>) button, background playback notifications, Bluetooth/headset controls, queue manager, and Sleep Timer.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td valign="top" width="50%">
      <h3>FAZA Browser (Optional Default)</h3>
      <ul>
        <li><strong>Your Choice, Anytime:</strong> Switch between <strong>Use FAZA Browser</strong> and <strong>Use Other Browser</strong> inside Browser Settings or open Android's system <code>ROLE_BROWSER</code> picker.</li>
        <li><strong>Privacy-Focused Browsing:</strong> Built-in Ad, Tracker &amp; Popup blocking, custom block rules, Bookmarks, History, and local Downloads management.</li>
        <li><strong>Safe Link Handling:</strong> Strictly validates incoming <code>http</code> / <code>https</code> URLs with automatic external-browser fallback and no self-redirect loops.</li>
        <li><strong>Hardened WebView Engine:</strong> Automatic DRI/emulator detection, Safe Mode fallback, deferred page load, and <code>onRenderProcessGone</code> crash recovery.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Vault, Photos, Doc &amp; Utilities</h3>
      <ul>
        <li><strong>AES-256-GCM Private Vault:</strong> 512 KB chunked encryption via Android Keystore, salted PBKDF2 PIN/recovery hashes, randomized keypad, biometric unlock, and 24h brute-force lockout.</li>
        <li><strong>Status Saver (WA &amp; Business):</strong> Separate persistable SAF folder access for WhatsApp and WhatsApp Business <code>.Statuses</code>, duplicate-free sorting, preview, save, and share.</li>
        <li><strong>Photo Resize Studio &amp; FAZA Doc:</strong> Resize JPG/PNG/WebP by px, presets, or <code>KB/MB</code> target size; scan multi-page documents offline and export PDF/JPG.</li>
        <li><strong>Smart Tools &amp; Material You:</strong> Multi-Calendar (English/Bangla + optional online holiday sync), Normal / EMI (IRR) / GST / Age calculators, Home Widgets, Dynamic Color, and GitHub auto-update checks.</li>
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
| **Single Tap** | Full Screen | Reveal or hide Playing UI *(supports optional **Tap-to-Hide Playing UI** &amp; landscape overlay toggle)* |
| **Double-Tap** | Left / Right Third | Stackable `-10s` / `+10s` seek |
| **Double-Tap** | Center Third | Toggle Play / Pause *(resets zoom when zoomed in)* |
| **Tap &amp; Swipe** | Full Screen | Live playback speed adjustment (`0.5×` – `5.0×`) |
| **Long-Press / Swipe** | Full Screen | Instant `2×` speed while held; drag to fine-tune `0.5×` – `5.0×` |
| **Pinch In / Out** | Full Screen | Smooth focal-point zoom (`100%` – `300%`) &amp; pan with live `%` HUD |

> [!TIP]
> Practice every gesture live inside **Setting → Player UI & Break Studio → Controls → Interactive Gesture Guide**.
> Use **Show More / Show Less** in the transparent Playing UI top bar for instant access to **Aspect Mode**, **PiP**, **Rotate**, **Screen Lock**, **Subtitles (CC)**, **Audio Tracks**, and **Video Equalizer**.

---

## Installation

1. Download **`FAZA-Player-v1.8-BETA.apk`** from [GitHub Releases](https://github.com/GOOININDIA/FAZA-Player/releases/latest).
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
| **Local-First Architecture** | Media libraries, edits, resized images, document scans, Private Vault (`AES-256-GCM`), playlists, browser history/bookmarks, EQ settings, and profile stay strictly on-device with zero ads and zero tracking SDKs. |
| **Least-Privilege Permissions** | Uses SAF + Photo Picker wherever possible, optional `ROLE_BROWSER` intent filters (`http`/`https`), scoped `<queries>` (`com.whatsapp`, `com.whatsapp.w4b`, `com.google.android.apps.youtube.music`, `http`/`https`), and keeps build secrets out of source control. |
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
