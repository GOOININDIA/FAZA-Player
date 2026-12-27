<div align="center">

<br />

<img src="Logo.png" alt="FAZA Player Logo" width="112" />

<h1>FAZA Player</h1>

<p>
  <strong>Local-first Video, Open-Source Music, Browser, Vault &amp; Smart Utilities for Android</strong><br />
  <sub>Audius Open Music &amp; 10-Band EQ &nbsp;·&nbsp; FAZA EMI Suite &nbsp;·&nbsp; FAZA GPRS Map Camera &nbsp;·&nbsp; Private Profile &amp; Birthday Wishes</sub>
</p>

<br />

<p>
  <a href="https://github.com/GOOININDIA/FAZA-Player/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-v1.9_(BETA)-D92662?style=for-the-badge&logo=android&logoColor=white" alt="Download v1.9 BETA APK" />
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
  <img src="https://img.shields.io/badge/Version-v1.9_(BETA)_•_Build_93-D92662?style=flat-square" alt="Version v1.9 BETA Build 93" />
  <img src="https://img.shields.io/badge/Android-7.0%2B_(API_24%2B)-181B20?style=flat-square&logo=android&logoColor=3DDC84" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Target_SDK-36-181B20?style=flat-square&logo=android&logoColor=3DDC84" alt="Target SDK 36" />
  <img src="https://img.shields.io/badge/Kotlin_%26_Compose-Material_3-181B20?style=flat-square&logo=kotlin&logoColor=7F52FF" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Media3_ExoPlayer_%2B_FFmpeg-Ready-181B20?style=flat-square" alt="Media3 ExoPlayer + FFmpeg" />
  <img src="https://img.shields.io/badge/Ads_%26_App_Servers-Zero-059669?style=flat-square" alt="Zero Ads & App Servers" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-2563EB?style=flat-square" alt="Apache License 2.0" />
</p>

<br />

<p>
  <a href="#preview">Preview</a> &nbsp;·&nbsp;
  <a href="#whats-new-in-v19-beta">What's New</a> &nbsp;·&nbsp;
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
      <strong>Cinema Video</strong><br />
      <sub>Media3 + FFmpeg, HW+/SW decoding, 100%–300% Pinch Zoom &amp; Tap-to-Hide Playing UI</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>FAZA Music (Audius)</strong><br />
      <sub>Open-Source Audius REST API v1, Synced LRCLIB Lyrics, 10-Band EQ &amp; Mini-Player (X)</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>FAZA EMI &amp; GPRS</strong><br />
      <sub>Standard / IRR / Flat-Reducing EMI Suite with PDF Export &amp; GPS Map Camera</sub>
      <br /><br />
    </td>
    <td align="center" width="25%">
      <br />
      <strong>Vault, Browser &amp; Profile</strong><br />
      <sub>AES-256 Vault, Refreshed PIN UI, Optional Default Browser, DOB Wishes &amp; Local Backup</sub>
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

## What's New in `v1.9 (BETA)`

> [!NOTE]
> Full changelog for **`v1.8 (BETA)` → `v1.9 (BETA)`** (`December 27, 2026`, `versionCode 93`). Also available inside the app at **Setting → About & Update → What's New**.

| Feature / Fix | Summary |
| :--- | :--- |
| **Open-Source Online Music (Audius)** | Powered by the keyless public **Audius REST API v1** (`api.audius.co/v1`, fallback `discoveryprovider.audius.co/v1`) with trending tracks, playlists, artists, search, direct HTTPS ExoPlayer streaming, redirect support, in-memory TTL caching, and synced **LRCLIB** lyrics. |
| **FAZA EMI Calculator Suite** | Added **Standard EMI**, **IRR Rate EMI**, and **Flat / Reducing Balance** calculators under **Work → Smart Utilities** with real-time Indian Rupee (`₹`) results, monthly amortization schedules, share/copy, and PDF export to `Downloads/FAZA EMI`. |
| **FAZA GPRS — GPS Map Camera** | Capture geo-tagged photos with live coordinates, customizable map overlays, templates, map explorer, and gallery settings inside the **Work** tab. |
| **Profile Setting & Strict 5-Change DOB Limit** | Moved **Name Edit**, **DOB Edit** (Material 3 Date Picker with validation & confirmation), and **Profile Backup / Restore** into **Setting → Profile Setting** with a permanent 5-change counter (`0/5` → `5/5`). |
| **Automatic Yearly Birthday Wishes** | Triggers a personalized Material 3 celebration once per calendar year (`Feb 29` → `Feb 28` in non-leap years) with confetti, floating balloons, sparkles, animated candles, dynamic uppercase name greeting, and a **Celebrate** replay button. |
| **Private Server-Free Device Backup** | Zero app servers: Name & DOB back up via Android Auto Backup / Device-to-Device Transfer and optional `SHA-256`-verified JSON (`faza_profile_backup.json`) using a monotonic change-counter merge. **Private Vault** stays strictly excluded from backups. |
| **Redesigned Vault PIN UI & Cleaner Me Tab** | Refreshed **Private Vault** PIN entry layout and streamlined the **Profile (Me)** tab to highlight your **FAZA CRAZY** avatar, display name, watch stats, and privacy card. |
| **Updated Guides & Documentation** | Updated the in-app **Application Guide**, interactive **Playing UI Guide**, redesigned **README.md**, **Privacy Policy (`index.html`)**, and **SECURITY.md** for `v1.9 (BETA)`. |

---

## Feature Suite

<table>
  <tr>
    <td valign="top" width="50%">
      <h3>Cinema Video Player</h3>
      <ul>
        <li><strong>HW+ / SW Decoding &amp; Fallback:</strong> Switch between <code>Auto</code>, <code>HW+</code>, and <code>SW</code> with FFmpeg audio decoding, tunneled playback, and frame-rate matching.</li>
        <li><strong>Playing UI Studio:</strong> Transparent top bar (<code>Show More / Less</code>), optional <strong>Tap-to-Hide Playing UI</strong> &amp; landscape overlays, Aspect Mode, Screen Lock, Rotate, and draggable PiP.</li>
        <li><strong>Smart Library:</strong> Quick Folder Search, pinned SAF folders, configurable <code>NEW</code> badges, floating <strong>Continue Playing</strong> button, and 5-second <strong>Restart</strong> pill.</li>
        <li><strong>Audio &amp; Subtitles:</strong> 5-band Video Equalizer, Bass Boost, optional <code>200%</code> Extra Volume, multi-audio switching, and external <code>.srt / .vtt / .ass</code> subtitles.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>FAZA Music &amp; 10-Band EQ</h3>
      <ul>
        <li><strong>Offline &amp; Audius Online:</strong> Browse local device music (<code>Home</code>, <code>Album</code>, <code>Artist</code>, <code>Folder</code>) or stream independent open-source music via the keyless public <strong>Audius REST API v1</strong>.</li>
        <li><strong>Synced Lyrics &amp; Local Library:</strong> Time-synced lyrics from <strong>LRCLIB</strong>, custom local playlists, and liked songs — zero accounts required.</li>
        <li><strong>10-Band Audio Equalizer:</strong> <code>31 Hz–16 kHz</code> sliders, 12 presets, Bass Boost, 3D Surround, Preamp (<code>-12 to +12 dB</code>), and ExoPlayer Stereo Balance (<code>L/R</code>).</li>
        <li><strong>Seamless Controls:</strong> Persistent mini-player with Clear (<code>X</code>) button, background media notifications, headset controls, queue manager, and Sleep Timer.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td valign="top" width="50%">
      <h3>FAZA EMI &amp; FAZA GPRS</h3>
      <ul>
        <li><strong>Standard EMI Calculator:</strong> Loan amount, annual rate, tenure (Months/Years), optional processing fee, repayment breakdown, and monthly amortization schedule.</li>
        <li><strong>IRR Rate EMI Calculator:</strong> Cash-flow-based monthly &amp; annualized effective IRR including processing fees, advance EMI, and other charges.</li>
        <li><strong>Flat / Reducing Balance &amp; PDF:</strong> Instant mode toggle, Indian Rupee (<code>₹</code>) formatting, zero-interest accuracy, copy/share summaries, and PDF export.</li>
        <li><strong>FAZA GPRS (GPS Map Camera):</strong> Live coordinate stamping, map overlays, customizable templates, interactive Map Explorer, gallery, and pausable location history.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Vault, Browser, Profile &amp; Tools</h3>
      <ul>
        <li><strong>AES-256-GCM Private Vault:</strong> 512 KB chunked encryption via Android Keystore, salted PBKDF2 PIN/recovery hashes, refreshed PIN UI, biometrics, and 24h brute-force lockout (excluded from backups).</li>
        <li><strong>Profile Setting &amp; Birthday Wishes:</strong> Edit Name &amp; DOB (5-change limit), export/restore <code>SHA-256</code>-verified JSON backups locally, and enjoy yearly Material 3 birthday celebrations.</li>
        <li><strong>FAZA Browser (Optional Default):</strong> Choose <strong>Use FAZA Browser</strong> or <strong>Use Other Browser</strong> (<code>ROLE_BROWSER</code>), ad/tracker blocking, bookmarks, history, downloads &amp; Safe Mode WebView recovery.</li>
        <li><strong>Doc, Photos &amp; Utilities:</strong> <strong>FAZA Doc</strong> offline scanner, WhatsApp &amp; Business <strong>Status Saver</strong>, <strong>Photo Resize Studio</strong>, Multi-Calendar, Normal/GST/Age calculators, Widgets &amp; Dynamic Color.</li>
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
> Use **Show More / Show Less** in the Playing UI top bar for quick access to **Aspect Mode**, **PiP**, **Rotate**, **Screen Lock**, **Subtitles (CC)**, **Audio Tracks**, and **Video Equalizer**.

---

## Installation

1. Download **`FAZA-Player-v1.9-BETA.apk`** from [GitHub Releases](https://github.com/GOOININDIA/FAZA-Player/releases/latest).
2. Open **Downloads**, tap the APK, choose **Package installer** (enable **Allow from this source** if prompted), and tap **Install**.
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
| **Local-First & Server-Free** | Media libraries, **FAZA EMI**, **FAZA Doc**, resized photos, playlists, browser data, **Name & DOB** (with `SHA-256` local JSON backup + Android device backup), and **Private Vault** (`AES-256-GCM`, excluded from backups) stay strictly off developer servers — zero ads, zero tracking SDKs. |
| **Least-Privilege Permissions** | Uses SAF + Photo Picker wherever possible, optional `CAMERA` & `LOCATION` (only for **FAZA Doc** / **FAZA GPRS**), optional `ROLE_BROWSER`, and keeps signing/build secrets out of source control. |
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
