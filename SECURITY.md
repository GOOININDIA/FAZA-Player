<div align="center">

<br />

<img src="Logo.png" alt="FAZA Player Logo" width="88" />

<h1>Security &amp; Privacy Policy</h1>

<p>
  <strong>FAZA Player</strong> (<code>apk.faza.go</code>) · <strong>v1.3 (BETA)</strong><br />
  <sub>Your media stays on your device — 100% local privacy, zero ads, and transparent security practices.</sub>
</p>

<p>
  <img src="https://img.shields.io/badge/Privacy-100%25_Local-00BFA5?style=flat-square" alt="100% Local Privacy" />
  <img src="https://img.shields.io/badge/Ads_%26_Tracking-Zero-10B981?style=flat-square" alt="Zero Ads & Tracking" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-2563EB?style=flat-square" alt="Apache License 2.0" />
  <img src="https://img.shields.io/badge/Updated-December_11,_2026-1F2937?style=flat-square" alt="Updated December 11, 2026" />
</p>

</div>

---

| Field | Details |
| :--- | :--- |
| **Application** | FAZA Player (`apk.faza.go`) |
| **Current Supported Version** | `v1.3 (BETA)` |
| **Developer & Publisher** | Mr. Rajbir Singh · Gooin India Pvt. Ltd. |
| **License** | [Apache License, Version 2.0](LICENSE) |
| **Effective Date** | December 11, 2026 |
| **Online Privacy Policy** | [https://gooinindia.github.io/FAZA-Player/](https://gooinindia.github.io/FAZA-Player/) |

---

## 1. Supported Versions

Only the latest release receives active security, privacy, and stability patches:

| Version | Status | Recommendation |
| :--- | :---: | :--- |
| **`v1.3 (BETA)`** | :white_check_mark: **Supported** | Recommended current release |
| `< v1.3 (BETA)` | :x: Unsupported | Update via **Setting → About & Update → Check Update** |

---

## 2. Reporting a Security or Privacy Vulnerability

> [!IMPORTANT]
> Please **do not** disclose security vulnerabilities, crash exploits, or privacy issues in public GitHub issues or public social channels. Report them privately so we can investigate and ship a fix safely first.

1. **Email:** Send details to **[heyrajbir.me@gmail.com](mailto:heyrajbir.me@gmail.com)** with the subject line: `FAZA Player Security Report`.
2. **Include:**
   - Your **Android OS version** and **FAZA Player version**
   - Clear **steps to reproduce** the issue
   - Relevant **screenshots, logcat output, or proof-of-concept** (if applicable)
3. **Response Process:** We will acknowledge your report promptly, evaluate the impact, prepare a fix for the next release, and coordinate disclosure once patched.

---

## 3. Privacy Commitment & Local-First Architecture

**Gooin India Pvt. Ltd.** ("we", "our", or "us") built **FAZA Player** as an offline-first local video and music player for Android. The app requires **no account**, **no sign-in**, and **no personal profile upload**.

> [!NOTE]
> **Key Guarantee:** FAZA Player does **not** collect, upload, sell, rent, or share your videos, music files, playback history, bookmarks, playlists, or personal identity with third-party advertisers or data brokers.

### Data Stored Strictly On Your Device

All app state and library metadata remain solely inside Android's private local storage (Room Database and DataStore):

- **Playback Progress & Resume Position:** Video URIs, titles, durations, and last-played timestamps so you can resume smoothly (including via the floating **Continue Playing** button).
- **Video Bookmarks & Notes:** Custom timestamps and labels you save inside videos.
- **Audio & Player Settings:** 5-band Equalizer presets, Bass Boost, playback speed, decoder mode (`Automatic / Hardware / Software`), subtitle styling, overlay studio preferences, theme mode, and Break Timer settings.
- **Custom Folders & Music Playlists:** Persistent folder access tokens granted through Android's Storage Access Framework (SAF) and local music playlists.
- **Local Profile Customization:** Any optional display name or profile image selected in the **Me** tab is stored strictly on-device.

None of this locally stored data is transmitted to our servers.

---

## 4. Android Permissions & Purpose

FAZA Player follows least-privilege access and requests only permissions required for core functionality:

| Permission | Purpose |
| :--- | :--- |
| `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`, `READ_MEDIA_VISUAL_USER_SELECTED`, `READ_EXTERNAL_STORAGE` *(Android ≤ 12)* | Scan, organize, and play local video and audio files stored on your device. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep local music playing smoothly in the background with Android system media controls. |
| `POST_NOTIFICATIONS` | Optional Break Timer eye-rest reminders and active media playback notification controls. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Check official GitHub Releases for updates, download release APKs you request, view the in-app Privacy Policy page, and open external links you tap. |

---

## 5. Network Requests, Updates & Third-Party Links

- **GitHub Releases API:** FAZA Player queries the read-only GitHub Releases API for `GOOININDIA/FAZA-Player` to check for newer releases. Only standard HTTP metadata (such as IP address and app version in `User-Agent`) reaches GitHub; no personal data, device IDs, or media lists are ever transmitted.
- **Direct APK Downloads:** When you trigger an update download, Android's built-in `DownloadManager` downloads the release APK directly from GitHub into your device's **Downloads** folder.
- **In-App Privacy Web Viewer:** Opening **Setting → About & Update → Privacy & Policy** loads the official static Privacy Policy page at `https://gooinindia.github.io/FAZA-Player/` inside a hardened WebView with crash recovery (`onRenderProcessGone`).
- **External Shortcuts:** Optional links such as **YouTube Music**, **GitHub Releases**, **Buy Me a Coffee**, **Apache License 2.0**, and developer contact channels open externally and are governed by their respective platform privacy policies.

---

## 6. Security Best Practices & Your Data Control

> [!TIP]
> **Verify Official Releases:** Always install FAZA Player only from our official [GitHub Releases](https://github.com/GOOININDIA/FAZA-Player/releases) page to ensure you are running an authentic, unmodified APK.

- **Delete Local Items Anytime:** Remove saved bookmarks, custom folders, or your local profile photo directly inside FAZA Player.
- **Manage Permissions:** Adjust or revoke media and notification permissions anytime in *Android Settings → Apps → FAZA Player → Permissions*.
- **Complete Wipe:** Clearing app storage in Android Settings or uninstalling FAZA Player permanently deletes all local databases and preferences.

---

## 7. Children's Privacy & Policy Updates

- **Children's Privacy:** FAZA Player is a general-purpose offline media player and does not knowingly collect personal information from children under 13 (or the minimum legal age in your jurisdiction). If a child has sent us personal information via email support, contact us and we will delete it immediately.
- **Policy Updates:** Changes to this Security & Privacy Policy will be reflected in this file and at [https://gooinindia.github.io/FAZA-Player/](https://gooinindia.github.io/FAZA-Player/) with an updated Effective Date.

---

## 8. Contact & Legal References

- **Developer & Publisher:** Mr. Rajbir Singh · Gooin India Pvt. Ltd.
- **Security & Privacy Email:** [heyrajbir.me@gmail.com](mailto:heyrajbir.me@gmail.com)
- **Official Repository:** [https://github.com/GOOININDIA/FAZA-Player](https://github.com/GOOININDIA/FAZA-Player)
- **License:** [Apache License, Version 2.0](LICENSE)
- **In-App Access:** **Setting → About & Update → Privacy & Policy** & **License (Apache 2.0)**

---

<div align="center">
  <sub>© 2026 Gooin India Pvt. Ltd. · FAZA Player (<code>apk.faza.go</code>) · Licensed under <a href="LICENSE">Apache License 2.0</a></sub>
</div>
