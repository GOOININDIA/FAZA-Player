<div align="center">

<br />

<img src="Logo.png" alt="FAZA Player" width="108" />

<h1>FAZA Player</h1>

<p>
  <strong>Minimalist, privacy-first local video &amp; music player for Android</strong><br />
  <sub>Precision single-gesture playback &nbsp;·&nbsp; 5-band audio equalizer &nbsp;·&nbsp; Timestamp bookmarks &nbsp;·&nbsp; Built-in utilities &nbsp;·&nbsp; Direct GitHub updates</sub>
</p>

<br />

<p>
  <a href="https://github.com/GOOININDIA/FAZA-Player/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-v1.4_(BETA)-D92662?style=for-the-badge&logo=android&logoColor=white" alt="Download v1.4 BETA APK" />
  </a>
  <a href="https://gooinindia.github.io/FAZA-Player/">
    <img src="https://img.shields.io/badge/Privacy_Policy-100%25_Local-059669?style=for-the-badge&logo=shield&logoColor=white" alt="Privacy Policy" />
  </a>
  <a href="https://buymeacoffee.com/FGa6Tc98UN">
    <img src="https://img.shields.io/badge/Support-Buy_Me_a_Coffee-181B20?style=for-the-badge&logo=buymeacoffee&logoColor=FFDD00" alt="Buy Me a Coffee" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-7.0%2B_(API_24%2B)-181B20?style=flat-square&logo=android&logoColor=3DDC84" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Stack-Kotlin_%26_Jetpack_Compose-181B20?style=flat-square&logo=kotlin&logoColor=7F52FF" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Engine-Media3_ExoPlayer_%2B_FFmpeg-181B20?style=flat-square" alt="Media3 ExoPlayer + FFmpeg" />
  <img src="https://img.shields.io/badge/Telemetry_%26_Ads-None-181B20?style=flat-square&color=059669" alt="Zero Ads & Tracking" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-181B20?style=flat-square&color=2563EB" alt="Apache License 2.0" />
</p>

<br />

<p>
  <a href="#interface-preview">Preview</a> &nbsp;·&nbsp;
  <a href="#whats-new-in-v14-beta">What's New</a> &nbsp;·&nbsp;
  <a href="#core-capabilities">Capabilities</a> &nbsp;·&nbsp;
  <a href="#playback-gestures">Gestures</a> &nbsp;·&nbsp;
  <a href="#installation">Installation</a> &nbsp;·&nbsp;
  <a href="#privacy-security--licensing">Privacy &amp; License</a> &nbsp;·&nbsp;
  <a href="#support--contact">Contact</a>
</p>

</div>

---

<table>
  <tr>
    <td align="center" width="25%">
      <strong>Minimalist Cinema Engine</strong><br />
      <sub>Media3 ExoPlayer + FFmpeg with HW+/SW decoding &amp; floating PiP</sub>
    </td>
    <td align="center" width="25%">
      <strong>5-Band EQ &amp; 200% Boost</strong><br />
      <sub>Real-time video &amp; music equalizer with Bass Boost &amp; 7 presets</sub>
    </td>
    <td align="center" width="25%">
      <strong>Offline Music &amp; Tools</strong><br />
      <sub>Local music player, multi-calendar, EMI, GST, Age &amp; Calc utilities</sub>
    </td>
    <td align="center" width="25%">
      <strong>Zero-Cloud Privacy</strong><br />
      <sub>No accounts, no ads, no trackers — all media stays on your device</sub>
    </td>
  </tr>
</table>

---

## Interface Preview

<div align="center">
  <table>
    <tr>
      <td align="center">
        <img src="01_preview.jpg" alt="FAZA Player Preview 1" width="196" />
      </td>
      <td align="center">
        <img src="02_preview.jpg" alt="FAZA Player Preview 2" width="196" />
      </td>
      <td align="center">
        <img src="03_preview.jpg" alt="FAZA Player Preview 3" width="196" />
      </td>
      <td align="center">
        <img src="04_preview.jpg" alt="FAZA Player Preview 4" width="196" />
      </td>
    </tr>
  </table>
</div>

---

## What's New in `v1.4 (BETA)`

> [!NOTE]
> Release highlights for **`v1.3 (BETA)` → `v1.4 (BETA)`** — also accessible in-app under **Setting → About & Update → What's New**.

| Area | Improvement |
| :--- | :--- |
| **Minimalist Playing UI** | Redesigned full-screen video player overlay with cleaner controls, balanced typography, and a distraction-free playback HUD. |
| **Unified Design Language** | Harmonized Home, Me, Tools, and secondary screens with the crisp minimalist cinema aesthetic of the Playing UI. |
| **Setting Tab Redesign** | Rebuilt Settings with rounded accordion cards for **Theme** and **HW Settings**, segmented pill selectors, and direct navigation cards. |
| **About & Update Redesign** | Elevated app identity card, side-by-side pill update actions, grouped **Guide & Support**, **Contact Us**, and **Legal** cards, plus instant UPI copy feedback. |
| **Single-Gesture Lock** | Unified the Playing UI gesture layer and timeline scrubber so only one gesture executes per touch interaction with zero accidental crossover. |
| **Latest-Only Updates** | Streamlined GitHub App Updates to show only the single latest official release cleanly with direct in-app APK downloads. |
| **Performance & Polish** | Resolved UI lag and playback bugs for smoother scrolling and scrubbing, accompanied by an updated **Application Guide**. |

---

## Core Capabilities

<table>
  <tr>
    <td valign="top" width="50%">
      <h3>Video Engine &amp; Local Library</h3>
      <ul>
        <li><strong>Smart Library Discovery:</strong> Deduplicated MediaStore scanning, persistent Storage Access Framework (SAF) folder pinning, and direct single-file playback.</li>
        <li><strong>Instant Continue Playing:</strong> Compact floating resume button on Home returns directly to your exact saved timestamp or active mini-player.</li>
        <li><strong>Flexible Hardware Decoding:</strong> Switch between <code>Auto</code>, <code>HW+</code>, and <code>SW</code> decoder pipelines with automatic software fallback, tunneled playback, and frame-rate matching.</li>
        <li><strong>Floating Mini-Player:</strong> Keep videos playing in a draggable overlay while navigating your library.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Audio Processing, Tracks &amp; Bookmarks</h3>
      <ul>
        <li><strong>5-Band Video Equalizer:</strong> Live <code>60Hz–14kHz</code> frequency control, Bass Boost (<code>0%–100%</code>), and 7 presets (<em>Flat, Bass Boost, Vocal, Cinema, Night Mode, Crisp Treble, Custom</em>).</li>
        <li><strong>200% Software Volume Boost:</strong> Amplify quiet audio tracks seamlessly via playback gestures or the Extra Volume control sheet.</li>
        <li><strong>Multi-Audio &amp; Subtitles:</strong> Switch embedded audio tracks, load external <code>.srt / .vtt / .ass</code> subtitles, and customize subtitle styling.</li>
        <li><strong>Timestamp Bookmarks:</strong> Pin labeled moments directly onto the timeline scrubber with <code>Prev / Next Mark</code> navigation and a global bookmarks index.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td valign="top" width="50%">
      <h3>Player UI Studio &amp; Eye-Care Breaks</h3>
      <ul>
        <li><strong>Customizable On-Screen Overlays:</strong> Configure live <em>Now Playing</em>, <em>Channel Name / PNG Logo</em>, <em>Running Time</em>, and <em>Next Video</em> overlays.</li>
        <li><strong>Automatic Break Timer:</strong> Mindful eye-rest reminders that automatically pause playback with <em>Resume Now</em> and <em>Snooze +5m</em> notification actions.</li>
        <li><strong>Display &amp; Lock Controls:</strong> Cycle <code>Fit / Fill / Zoom</code> aspect ratios, pinch-to-zoom smoothly, or lock touch input during playback.</li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Offline Music, Utilities &amp; Updates</h3>
      <ul>
        <li><strong>Offline Music Player:</strong> Dedicated local audio player with 5-band Music EQ, Bass Boost, Crossfade (<code>0–12s</code>), Skip Silence, Sleep Timer, playlists, Home Screen Widget, and quick YouTube Music launch.</li>
        <li><strong>Built-In Daily Utilities:</strong> English &amp; Bangla Multi-Calendar, Normal Calculator, EMI Calculator (with IRR), GST Calculator (CGST/SGST/IGST), Age Calculator, and a Quick-Launch Home Widget.</li>
        <li><strong>Direct GitHub Releases:</strong> Automated latest-release checks with live in-app APK download progress.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Playback Gestures

| Gesture | Active Zone | Action |
| :--- | :---: | :--- |
| **Swipe Up / Down** | Left Half | Adjust screen brightness |
| **Swipe Up / Down** | Right Half | Adjust volume (up to **200%** boost when enabled) |
| **Swipe Left / Right** | Full Screen | Precision timeline scrub / seek |
| **Double-Tap** | Left / Right Third | Stackable `-10s` / `+10s` jump |
| **Double-Tap** | Center Third | Toggle Play / Pause |
| **Press &amp; Hold** | Full Screen | Temporary `2×` playback speed |
| **Pinch In / Out** | Full Screen | Switch video aspect mode (`Fit` / `Zoom` / `Fill`) |

> [!TIP]
> **Strict Single-Gesture Exclusivity:** Once a gesture engages during a touch interaction, all competing gestures remain locked out until all fingers are lifted—ensuring brightness, volume, scrubbing, pinch-to-zoom, and `2×` hold never interfere with one another.

---

## Installation

> [!TIP]
> Download **`FAZA-Player-v1.4-BETA.apk`** from [GitHub Releases](https://github.com/GOOININDIA/FAZA-Player/releases/latest), then follow the steps below. If prompted by Android for the first time, enable **Allow from this source** for your browser or file manager.

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <strong>1. Open APK with Package Installer</strong><br />
      <sub>Open <strong>Downloads</strong>, tap <code>FAZA-Player-v1.4-BETA.apk</code>, and select <strong>Package installer</strong>.</sub><br /><br />
      <img src="01_installationguide.jpg" alt="Step 1: Open APK with Package Installer" width="232" />
    </td>
    <td align="center" valign="top" width="50%">
      <strong>2. Confirm Installation</strong><br />
      <sub>When prompted <em>"Install this app?"</em> for <strong>FAZA Player</strong>, tap <strong>Install</strong>.</sub><br /><br />
      <img src="02_installationguide.jpg" alt="Step 2: Tap Install" width="232" />
    </td>
  </tr>
</table>

> [!IMPORTANT]
> **Play Protect Notice:** Because FAZA Player BETA is distributed directly via GitHub Releases rather than the Google Play Store, Play Protect may display *"App scan recommended"*. Tap **More details** → **Install without scanning** (or choose **Scan app** if you prefer a Play Protect scan first).

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <strong>3. Expand Play Protect Options</strong><br />
      <sub>Tap <strong>More details</strong> on the Play Protect prompt.</sub><br /><br />
      <img src="03_installationguide.jpg" alt="Step 3: Tap More details" width="232" />
    </td>
    <td align="center" valign="top" width="50%">
      <strong>4. Proceed with Official APK</strong><br />
      <sub>Tap <strong>Install without scanning</strong> to continue installing.</sub><br /><br />
      <img src="04_installationguide.jpg" alt="Step 4: Tap Install without scanning" width="232" />
    </td>
  </tr>
</table>

<div align="center">
  <table>
    <tr>
      <td align="center">
        <strong>5. Launch FAZA Player</strong><br />
        <sub>Tap <strong>OPEN</strong>, grant local media access, and start playing your videos and music.</sub><br /><br />
        <img src="05_installationguide.jpg" alt="Step 5: Tap Open" width="232" />
      </td>
    </tr>
  </table>
</div>

---

## Privacy, Security & Licensing

<table>
  <tr>
    <td valign="top" width="50%">
      <h3>Privacy &amp; Security</h3>
      <p>
        FAZA Player stores your videos, music, playback progress, bookmarks, playlists, and profile <strong>100% locally on your device</strong>—with zero advertisements and zero tracking SDKs.
      </p>
      <ul>
        <li><strong>Web Policy:</strong> <a href="https://gooinindia.github.io/FAZA-Player/">gooinindia.github.io/FAZA-Player</a></li>
        <li><strong>Security Disclosure:</strong> <a href="SECURITY.md">SECURITY.md</a></li>
        <li><strong>In-App Access:</strong> <em>Setting → About &amp; Update → Privacy &amp; Policy</em></li>
      </ul>
    </td>
    <td valign="top" width="50%">
      <h3>Apache License 2.0</h3>
      <p>
        <strong>FAZA Player</strong> (<code>apk.faza.go</code>) is released under the <strong>Apache License, Version 2.0</strong>.<br />
        Copyright &copy; 2026 <strong>Gooin India Pvt. Ltd. / Mr. Rajbir Singh</strong>.
      </p>
      <ul>
        <li><strong>Permissions:</strong> Commercial use, modification, distribution, patent use, and private use.</li>
        <li><strong>Conditions:</strong> Preserve copyright and license notices and document material modifications.</li>
        <li><strong>Full Text:</strong> <a href="LICENSE">LICENSE</a> · <a href="https://www.apache.org/licenses/LICENSE-2.0">apache.org/licenses/LICENSE-2.0</a></li>
      </ul>
    </td>
  </tr>
</table>

---

## Support & Contact

<div align="center">

<p>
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
  <strong>Made in India 🇮🇳</strong><br />
  <sub>Crafted by <strong>Mr. Rajbir Singh</strong> &nbsp;·&nbsp; <strong>Gooin India Pvt. Ltd.</strong> &nbsp;·&nbsp; <a href="LICENSE">Apache License 2.0</a></sub>
</p>

</div>
