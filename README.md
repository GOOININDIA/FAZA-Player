<div align="center">

<br />

<img src="Logo.png" alt="FAZA Player Logo" width="116" />

<h1>FAZA Player</h1>

<p>
  <strong>Privacy-first local video &amp; music player for Android</strong><br />
  <sub>Pro-grade playback gestures · 5-band audio equalizer · Timestamp bookmarks · Built-in utilities · Automatic GitHub updates</sub>
</p>

<br />

<p>
  <a href="https://github.com/GOOININDIA/FAZA-Player/releases">
    <img src="https://img.shields.io/badge/Download_APK-v1.4_(BETA)-E91E63?style=for-the-badge&logo=android&logoColor=white" alt="Download v1.4 BETA APK" />
  </a>
  <a href="https://gooinindia.github.io/FAZA-Player/">
    <img src="https://img.shields.io/badge/Privacy_Policy-100%25_Local-00BFA5?style=for-the-badge&logo=shield&logoColor=white" alt="Privacy Policy" />
  </a>
  <a href="https://buymeacoffee.com/FGa6Tc98UN">
    <img src="https://img.shields.io/badge/Buy_Me_a_Coffee-Support-FFDD00?style=for-the-badge&logo=buymeacoffee&logoColor=000000" alt="Buy Me a Coffee" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-1F2937?style=flat-square&logo=android&logoColor=3DDC84" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Built_With-Kotlin_%26_Jetpack_Compose-1F2937?style=flat-square&logo=kotlin&logoColor=7F52FF" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Engine-Media3_ExoPlayer_%2B_FFmpeg-1F2937?style=flat-square" alt="Media3 ExoPlayer + FFmpeg" />
  <img src="https://img.shields.io/badge/Ads_%26_Tracking-Zero-1F2937?style=flat-square&color=10B981" alt="Zero Ads & Tracking" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-1F2937?style=flat-square&labelColor=1F2937&color=2563EB" alt="Apache License 2.0" />
</p>

<br />

<p>
  <a href="#app-preview">App Preview</a> &nbsp;·&nbsp;
  <a href="#whats-new-in-v14-beta">What's New</a> &nbsp;·&nbsp;
  <a href="#feature-overview">Features</a> &nbsp;·&nbsp;
  <a href="#quick-playback-gestures">Gestures</a> &nbsp;·&nbsp;
  <a href="#installation-guide">Install Guide</a> &nbsp;·&nbsp;
  <a href="#privacy-security--apache-20-license">Privacy &amp; License</a> &nbsp;·&nbsp;
  <a href="#support--contact">Contact</a>
</p>

</div>

---

<table>
  <tr>
    <td align="center" width="25%">
      <strong>Cinema Playback</strong><br />
      <sub>Media3 ExoPlayer + FFmpeg with HW/SW decoding &amp; floating PiP</sub>
    </td>
    <td align="center" width="25%">
      <strong>5-Band EQ &amp; 200% Boost</strong><br />
      <sub>Live video &amp; music equalizer with Bass Boost &amp; 7 sound profiles</sub>
    </td>
    <td align="center" width="25%">
      <strong>Music &amp; Daily Tools</strong><br />
      <sub>Offline music player, multi-calendar, EMI, GST, Age &amp; Calc widgets</sub>
    </td>
    <td align="center" width="25%">
      <strong>100% Local Privacy</strong><br />
      <sub>No account, no ads, no tracking — your media stays on device</sub>
    </td>
  </tr>
</table>

---

## App Preview

<div align="center">
  <table>
    <tr>
      <td align="center">
        <img src="01_preview.jpg" alt="FAZA Player Preview 1" width="168" />
      </td>
      <td align="center">
        <img src="02_preview.jpg" alt="FAZA Player Preview 2" width="168" />
      </td>
      <td align="center">
        <img src="03_preview.jpg" alt="FAZA Player Preview 3" width="168" />
      </td>
      <td align="center">
        <img src="04_preview.jpg" alt="FAZA Player Preview 4" width="168" />
      </td>
      <td align="center">
        <img src="05_preview.jpg" alt="FAZA Player Preview 5" width="168" />
      </td>
    </tr>
  </table>
</div>

---

## What's New in `v1.4 (BETA)`

> [!NOTE]
> Highlights upgraded from **`v1.3 (BETA)` → `v1.4 (BETA)`** — also shown automatically in-app after updating under **Setting → About & Update → What's New**.

| Update | What Improved |
| :--- | :--- |
| **Minimalist Video Playing UI** | Redesigned the full-screen video player overlay with cleaner controls, balanced spacing, and a distraction-free minimalist HUD. |
| **Unified App-Wide Design** | Aligned Home, Me, Tools, and secondary screens with the crisp minimalist visual language of the new Playing UI. |
| **Redesigned Setting Tab** | Rebuilt Settings with sleek rounded accordion cards for **Theme** and **HW Settings**, segmented pill selectors, and streamlined navigation cards. |
| **Redesigned About & Update UI** | New elevated app identity card, side-by-side pill update actions, grouped **Guide & Support**, **Contact Us**, and **Legal** cards, plus quick UPI copy feedback. |
| **Strict Single-Gesture Lock** | Unified the Playing UI gesture layer and timeline scrubber so only one gesture runs per touch interaction with zero accidental crossover between seek, brightness, volume, pinch, or 2× hold. |
| **Latest-Only GitHub Updates** | Streamlined in-app GitHub updates to cleanly display only the single latest official release with direct APK download support. |
| **Performance & Bug Fixes** | Eliminated UI lag across lists and playback screens, improved responsiveness, and refreshed the built-in **Application Guide**. |

---

## Feature Overview

<table>
  <tr>
    <td valign="top" width="50%">
      <h3>Video Engine &amp; Smart Library</h3>
      <ul>
        <li><strong>Automatic Folder Discovery &amp; SAF:</strong> Deduplicated MediaStore scanning, persistent custom folder pinning, and direct single-file playback.</li>
        <li><strong>Floating Continue Playing:</strong> Instant one-tap resume from your exact saved position, even after restarting the app.</li>
        <li><strong>Media3 ExoPlayer + FFmpeg:</strong> Automatic, Hardware, and Software decoder modes with fallback and frame-rate matching.</li>
        <li><strong>Draggable PiP Mini-Player:</strong> Keep watching in a floating window while browsing your library.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Pro Playback, Audio &amp; Bookmarks</h3>
      <ul>
        <li><strong>5-Band Video Equalizer:</strong> Real-time <code>60Hz–14kHz</code> EQ, Bass Boost (<code>0%–100%</code>), and 7 presets (<em>Flat, Bass Boost, Vocal, Cinema, Night Mode, Crisp Treble, Custom</em>).</li>
        <li><strong>200% Software Volume Boost:</strong> Amplify quiet audio tracks smoothly right from gestures or the Extra Volume sheet.</li>
        <li><strong>Multi-Audio &amp; Subtitles:</strong> Switch audio languages, load external <code>.srt / .vtt / .ass</code> files, and pick from 5 subtitle styles.</li>
        <li><strong>Timestamp Bookmarks:</strong> Save labeled moments with seek-bar markers, jump via <code>Prev / Next Mark</code>, and browse globally.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td valign="top" width="50%">
      <h3>Personalization &amp; Mindful Breaks</h3>
      <ul>
        <li><strong>Player UI &amp; Overlays Studio:</strong> Customize live on-screen badges including Now Playing, Channel Name / PNG Logo, Running Time, and Next Video.</li>
        <li><strong>Automatic Break Timer:</strong> Recurring eye-rest reminders that pause playback automatically with <em>Resume Now</em> &amp; <em>Snooze +5m</em> notification controls.</li>
        <li><strong>Aspect Ratio &amp; Screen Lock:</strong> Cycle <code>Fit / Fill / Zoom</code>, pinch-to-zoom smoothly, or lock touch input cleanly.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Offline Music, Tools &amp; Auto Updates</h3>
      <ul>
        <li><strong>Local &amp; Online Music:</strong> Offline music player with 5-band Music EQ, Bass Boost, Crossfade (<code>0–12s</code>), Skip Silence, Sleep Timer, playlists, and Home Screen Widget — plus quick YouTube Music launch.</li>
        <li><strong>Built-in Utilities:</strong> English &amp; Bangla Multi-Calendar, Normal Calculator, EMI Calculator (with optional IRR), GST Calculator (CGST/SGST/IGST), Age Calculator, and a Quick-Launch Home Widget.</li>
        <li><strong>Direct GitHub APK Updates:</strong> Automatic release checks with in-app download progress.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Quick Playback Gestures

| Gesture | Screen Area | Action |
| :--- | :---: | :--- |
| **Swipe Up / Down** | Left Side | Adjust screen brightness |
| **Swipe Up / Down** | Right Side | Adjust volume (up to **200%** boost when enabled) |
| **Swipe Left / Right** | Anywhere | Precision timeline scrub / seek |
| **Double-Tap** | Left / Right | Stackable `-10s` / `+10s` jump |
| **Press & Hold** | Anywhere | Temporary `2×` fast playback |
| **Pinch In / Out** | Anywhere | Smooth zoom in / fit to screen |

> [!TIP]
> **One-Gesture-at-a-Time Lock:** Once a gesture activates during a touch, all other gestures stay locked out until you lift your fingers so brightness, volume, seek, pinch, and `2×` hold never interfere with each other.

---

## Installation Guide

> [!TIP]
> Download **`FAZA-Player-v1.4-BETA.apk`** from [GitHub Releases](https://github.com/GOOININDIA/FAZA-Player/releases), then follow the visual steps below. If prompted to allow unknown apps from your file manager or browser, toggle **Allow from this source** once.

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <strong>Step 1 — Open APK with Package Installer</strong><br />
      <sub>Open <strong>Downloads</strong>, tap <code>FAZA-Player-v1.4-BETA.apk</code>, and choose <strong>Package installer</strong>.</sub><br /><br />
      <img src="01_installationguide.jpg" alt="Step 1: Open APK with Package Installer" width="240" />
    </td>
    <td align="center" valign="top" width="50%">
      <strong>Step 2 — Tap "Install"</strong><br />
      <sub>When Android asks <em>"Install this app?"</em> for <strong>FAZA Player</strong>, tap <strong>Install</strong>.</sub><br /><br />
      <img src="02_installationguide.jpg" alt="Step 2: Tap Install" width="240" />
    </td>
  </tr>
</table>

> [!IMPORTANT]
> **Google Play Protect Prompt:** Because FAZA Player BETA is distributed directly through GitHub instead of the Google Play Store, Play Protect may show *"App scan recommended"*. Tap **More details** → **Install without scanning** (or tap **Scan app** if you prefer Google to scan it first).

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <strong>Step 3 — Tap "More details"</strong><br />
      <sub>Expand the Play Protect options dialog.</sub><br /><br />
      <img src="03_installationguide.jpg" alt="Step 3: Tap More details on Play Protect prompt" width="240" />
    </td>
    <td align="center" valign="top" width="50%">
      <strong>Step 4 — Tap "Install without scanning"</strong><br />
      <sub>Proceed with installing the official GitHub APK.</sub><br /><br />
      <img src="04_installationguide.jpg" alt="Step 4: Tap Install without scanning" width="240" />
    </td>
  </tr>
</table>

<div align="center">
  <table>
    <tr>
      <td align="center">
        <strong>Step 5 — Installation Complete — Tap "OPEN"</strong><br />
        <sub>Launch <strong>FAZA Player</strong>, grant media access, and enjoy your videos &amp; music!</sub><br /><br />
        <img src="05_installationguide.jpg" alt="Step 5: Installation Success - Tap Open" width="240" />
      </td>
    </tr>
  </table>
</div>

---

## Privacy, Security & Apache 2.0 License

<table>
  <tr>
    <td valign="top" width="50%">
      <h3>Privacy &amp; Security Policy</h3>
      <p>
        FAZA Player keeps your videos, music, playback progress, bookmarks, playlists, and profile <strong>100% local on your device</strong> with zero ads and zero tracking SDKs.
      </p>
      <ul>
        <li><strong>Online Policy:</strong> <a href="https://gooinindia.github.io/FAZA-Player/">gooinindia.github.io/FAZA-Player</a></li>
        <li><strong>Repository Document:</strong> <a href="SECURITY.md">SECURITY.md</a></li>
        <li><strong>In-App:</strong> <em>Setting → About &amp; Update → Privacy &amp; Policy</em></li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Apache License 2.0</h3>
      <p>
        <strong>FAZA Player</strong> (<code>apk.faza.go</code>) is licensed under the <strong>Apache License, Version 2.0</strong> — Copyright © 2026 <strong>Gooin India Pvt. Ltd. / Mr. Rajbir Singh</strong>.
      </p>
      <ul>
        <li><strong>Permissions:</strong> Commercial use, modification, distribution, patent use, and private use.</li>
        <li><strong>Conditions:</strong> Include the original license &amp; copyright notice and state significant changes.</li>
        <li><strong>Full Terms:</strong> Read <a href="LICENSE">LICENSE</a>, visit <a href="https://www.apache.org/licenses/LICENSE-2.0">apache.org/licenses/LICENSE-2.0</a>, or open <em>Setting → About &amp; Update → License</em>.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Support & Contact

<div align="center">

<p>
  <a href="mailto:heyrajbir.me@gmail.com">
    <img src="https://img.shields.io/badge/Gmail-heyrajbir.me%40gmail.com-EA4335?style=for-the-badge&logo=gmail&logoColor=white" alt="Gmail" />
  </a>
  <a href="https://github.com/GOOININDIA/FAZA-Player">
    <img src="https://img.shields.io/badge/GitHub-GOOININDIA-181717?style=for-the-badge&logo=github&logoColor=white" alt="GitHub" />
  </a>
  <a href="https://t.me/fazaplayer">
    <img src="https://img.shields.io/badge/Telegram-@fazaplayer-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram" />
  </a>
</p>

<p>
  <a href="https://www.instagram.com/heyrajbir_?bqrl=cTVuYXdqc2lpenVz">
    <img src="https://img.shields.io/badge/Instagram-@heyrajbir__-E4405F?style=for-the-badge&logo=instagram&logoColor=white" alt="Instagram" />
  </a>
  <a href="https://www.facebook.com/share/1Dh3nV7AC8/">
    <img src="https://img.shields.io/badge/Facebook-Follow-1877F2?style=for-the-badge&logo=facebook&logoColor=white" alt="Facebook" />
  </a>
  <a href="https://buymeacoffee.com/FGa6Tc98UN">
    <img src="https://img.shields.io/badge/Buy_Me_a_Coffee-Support_Dev-FFDD00?style=for-the-badge&logo=buymeacoffee&logoColor=000000" alt="Buy Me a Coffee" />
  </a>
</p>

<br />

<p>
  <strong>Made with pride in India 🇮🇳</strong><br />
  <sub>Developed by <strong>Mr. Rajbir Singh</strong> · <strong>Gooin India Pvt. Ltd.</strong> · Licensed under <a href="LICENSE">Apache License 2.0</a></sub>
</p>

</div>
