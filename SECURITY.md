<div align="center">

<br />

<img src="Logo.png" alt="FAZA Player Logo" width="88" />

<h1>Security &amp; Privacy Policy</h1>

<p>
  <strong>FAZA Player</strong> (<code>apk.faza.go</code>) · <strong>v1.6 (BETA)</strong><br />
  <sub>Your media stays on your device — 100% local privacy, AES-256 Private Vault, offline Photo Resize &amp; FAZA Doc, FAZA TRANSFER, zero ads, and transparent security practices.</sub>
</p>

<p>
  <img src="https://img.shields.io/badge/Privacy-100%25_Local-00BFA5?style=flat-square" alt="100% Local Privacy" />
  <img src="https://img.shields.io/badge/Private_Vault-AES--256--GCM-6366F1?style=flat-square" alt="AES-256-GCM Private Vault" />
  <img src="https://img.shields.io/badge/Ads_%26_Tracking-Zero-10B981?style=flat-square" alt="Zero Ads & Tracking" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-2563EB?style=flat-square" alt="Apache License 2.0" />
  <img src="https://img.shields.io/badge/Updated-December_15,_2026-1F2937?style=flat-square" alt="Updated December 15, 2026" />
</p>

</div>

---

| Field | Details |
| :--- | :--- |
| **Application** | FAZA Player (`apk.faza.go`) |
| **Current Supported Version** | `v1.6 (BETA)` |
| **Developer & Publisher** | Mr. Rajbir Singh · Gooin India Pvt. Ltd. |
| **License** | [Apache License, Version 2.0](LICENSE) |
| **Effective Date** | December 15, 2026 |
| **Online Privacy Policy** | [https://gooinindia.github.io/FAZA-Player/](https://gooinindia.github.io/FAZA-Player/) |

---

## 1. Supported Versions

Only the latest release receives active security, privacy, and stability patches:

| Version | Status | Recommendation |
| :--- | :---: | :--- |
| **`v1.6 (BETA)`** | :white_check_mark: **Supported** | Recommended current release |
| `< v1.5 (BETA)` | :x: Unsupported | Update via **Setting → About & Update → Check Update** |

---

## 2. Reporting a Security or Privacy Vulnerability

> [!IMPORTANT]
> Please **do not** disclose security vulnerabilities, crash exploits, encryption flaws, or privacy issues in public GitHub issues or public social channels. Report them privately so we can investigate and ship a fix safely first.

1. **Email:** Send details to **[heyrajbir.me@gmail.com](mailto:heyrajbir.me@gmail.com)** with the subject line: `FAZA Player Security Report`.
2. **Include:**
   - Your **Android OS version** and **FAZA Player version**
   - Clear **steps to reproduce** the issue
   - Relevant **screenshots, logcat output, or proof-of-concept** (if applicable)
3. **Response Process:** We will acknowledge your report promptly, evaluate the impact, prepare a fix for the next release, and coordinate disclosure once patched.

---

## 3. Privacy Commitment & Local-First Architecture

**Gooin India Pvt. Ltd.** ("we", "our", or "us") built **FAZA Player** as an offline-first local video, photo, and music player for Android. The app requires **no account**, **no sign-in**, and **no personal profile upload**.

> [!NOTE]
> **Key Guarantee:** FAZA Player does **not** collect, upload, sell, rent, or share your videos, photos, music files, Private Vault items, local transfer history, playback progress, bookmarks, playlists, or personal identity with third-party advertisers or data brokers.

### Data Stored Strictly On Your Device

All app state, encrypted vault items, and library metadata remain solely inside Android's private local storage (Room Database, DataStore, and sandboxed internal storage):

- **Playback Progress, Quick Search & NEW Period Tags:** Video URIs, titles, durations, last-played timestamps (powering **Continue Playing** and the 5-second **Restart** control), and opened folder/video states for configurable `NEW` period badges. Quick folder search filtering runs purely in memory on-device.
- **Video Bookmarks & Notes:** Custom timestamps and labels you save inside videos.
- **Audio & Player Settings:** 5-band Equalizer presets, Bass Boost, optional Extra Volume preference, Tap & Swipe Playback Speed Gesture toggle, `100%–300%` Pinch-to-Zoom settings, optional **Tap to Hide Playing UI** & landscape overlay visibility toggles, decoder mode (`Automatic / Hardware / Software`), subtitle styling, overlay studio preferences, Material You / Dynamic Color theme mode, and Break Timer settings.
- **Custom Media, Photo Folders, Resize & Playlists:** Persistent folder access tokens granted through Android's Storage Access Framework (SAF), scanned device photo albums, local music playlists, and resized photos saved locally to `Pictures/FAZA Player/Resized Photos` (leaving original photos intact).
- **FAZA Doc Scanned Documents:** Document captures, edits, folders, and PDF/JPG exports live strictly inside sandboxed app-private storage (`files/faza_doc` and `cache/faza_doc_exports`) and use scoped temporary `FileProvider` URIs only when you explicitly choose **Share**.
- **Local Profile & FAZA CRAZY Avatar:** Your selected **FAZA CRAZY** Material You geometric vector emoji, tone palette, optional display name, or Photo Picker image in the **Me** tab is stored strictly on-device.

None of this locally stored data is transmitted to our servers.

---

## 4. Private Vault Security Architecture

FAZA Player includes an on-device **Private Vault** designed to protect sensitive videos, photos, audio files, and documents locally:

- **AES-256-GCM Chunked Encryption:** Every imported file is encrypted in authenticated 512 KB `AES-256-GCM` chunks using unique per-file Data Encryption Keys wrapped by a device-bound **Android Keystore** master key, with `SHA-256` integrity verification.
- **PIN, Randomized Keypad & Brute-Force Lockout:** Your 4-digit PIN and one-time 8-character Recovery Code (`XXXX-XXXX`) are stored exclusively as salted `PBKDF2-HMAC-SHA256` hashes (32-byte random salt)—never in plaintext. The randomized keypad mitigates shoulder-surfing and smudge patterns, optional biometric unlock uses Android system APIs (`USE_BIOMETRIC`), and 10 consecutive wrong attempts trigger a **24-hour lockout**.
- **Gallery, Recents & Auto-Lock Protection:** Once encrypted copies are verified, originals are removed from public folders/MediaStore (with Android OS confirmation when required). Recents screenshot previews are disabled on Android 13+ (`setRecentsScreenshotEnabled(false)`), and the vault locks automatically when exiting or switching apps.
- **No Cloud Backup — Uninstall Warning:** Because Private Vault is 100% offline with zero cloud sync, **uninstalling FAZA Player, clearing app storage, or selecting Reset & Erase Vault permanently deletes all encrypted files**. Always restore locked files to device storage before uninstalling or switching devices. Review full details anytime inside **Private Vault → Privacy & Policy**.

---

## 5. Offline FAZA TRANSFER Security

- **Local-Only Peer-to-Peer Server:** **FAZA TRANSFER** hosts a temporary local HTTP server strictly over your device's Wi-Fi LAN or mobile hotspot to transfer videos, photos, installed apps (APKs), music, and files between nearby devices—zero internet bandwidth and zero external servers are involved.
- **User-Controlled Sessions:** Transfers run only while you explicitly start a sending or receiving session inside FAZA TRANSFER and stop immediately when closed.
- **Trusted Network Guidance:** Use FAZA TRANSFER only on trusted private Wi-Fi networks or your personal mobile hotspot so untrusted devices on public networks cannot reach your local transfer session.

---

## 6. Android Permissions & Purpose

FAZA Player follows least-privilege access and requests only permissions required for core functionality:

| Permission | Purpose |
| :--- | :--- |
| `READ_MEDIA_VIDEO`, `READ_MEDIA_IMAGES`, `READ_MEDIA_AUDIO`, `READ_MEDIA_VISUAL_USER_SELECTED`, `READ_EXTERNAL_STORAGE` *(Android ≤ 12)* | Scan, organize, resize, and play local video, photo, and audio folders stored on your device (individual photo picks also use Android Photo Picker). |
| `CAMERA` *(Optional — `android.hardware.camera` required=false)* | Requested only when you tap Camera Scan inside **FAZA Doc** to capture documents locally on-device. Never uploads or records background frames. |
| `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE` | Discover nearby devices and host offline peer-to-peer **FAZA TRANSFER** sessions over your local Wi-Fi or hotspot. |
| `USE_BIOMETRIC` | Optional device fingerprint or face unlock for **Private Vault** (handled entirely by Android's secure biometric APIs). |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep local music playing smoothly in the background with Android system media controls. |
| `POST_NOTIFICATIONS` | Optional Break Timer eye-rest reminders, active media playback controls, and saved Resized Photo notifications. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Check official GitHub Releases for updates, download release APKs you request, host local LAN sessions for offline FAZA TRANSFER, view the in-app Privacy Policy page, and open external links you tap. |

---

## 7. Network Requests, Updates & Third-Party Links

- **GitHub Releases API:** FAZA Player queries the read-only GitHub Releases API for `GOOININDIA/FAZA-Player` to check for the latest official release. Only standard HTTP metadata (such as IP address and app version in `User-Agent`) reaches GitHub; no personal data, device IDs, Private Vault contents, or media lists are ever transmitted.
- **Direct APK Downloads:** When you trigger an update download, Android's built-in `DownloadManager` downloads the official release APK directly from GitHub into your device's **Downloads** folder.
- **In-App Privacy Web Viewer:** Opening **Setting → About & Update → Privacy & Policy** loads the official static Privacy Policy page at `https://gooinindia.github.io/FAZA-Player/` inside a hardened WebView with crash recovery (`onRenderProcessGone`).
- **External Shortcuts:** Optional links such as **GitHub Releases**, **Buy Me a Coffee**, **Apache License 2.0**, and developer contact channels open externally and are governed by their respective platform privacy policies.

---

## 8. Security Best Practices & Your Data Control

> [!TIP]
> **Verify Official Releases:** Always install FAZA Player only from our official [GitHub Releases](https://github.com/GOOININDIA/FAZA-Player/releases) page to ensure you are running an authentic, unmodified APK.

- **Delete Local Items Anytime:** Remove saved bookmarks, custom folders, Private Vault files, or your local profile photo directly inside FAZA Player.
- **Manage Permissions:** Adjust or revoke media and notification permissions anytime in *Android Settings → Apps → FAZA Player → Permissions*.
- **Complete Wipe:** Clearing app storage in Android Settings or uninstalling FAZA Player permanently deletes all local databases, preferences, and encrypted Private Vault files.

---

## 9. Children's Privacy & Policy Updates

- **Children's Privacy:** FAZA Player is a general-purpose offline media player and does not knowingly collect personal information from children under 13 (or the minimum legal age in your jurisdiction). If a child has sent us personal information via email support, contact us and we will delete it immediately.
- **Policy Updates:** Changes to this Security & Privacy Policy will be reflected in this file and at [https://gooinindia.github.io/FAZA-Player/](https://gooinindia.github.io/FAZA-Player/) with an updated Effective Date.

---

## 10. Contact & Legal References

- **Developer & Publisher:** Mr. Rajbir Singh · Gooin India Pvt. Ltd.
- **Security & Privacy Email:** [heyrajbir.me@gmail.com](mailto:heyrajbir.me@gmail.com)
- **Official Repository:** [https://github.com/GOOININDIA/FAZA-Player](https://github.com/GOOININDIA/FAZA-Player)
- **License:** [Apache License, Version 2.0](LICENSE)
- **In-App Access:** **Setting → About & Update → Privacy & Policy**, **Private Vault → Privacy & Policy**, & **License (Apache 2.0)**

---

<div align="center">
  <sub>© 2026 Gooin India Pvt. Ltd. · FAZA Player (<code>apk.faza.go</code>) · v1.6 (BETA) · Licensed under <a href="LICENSE">Apache License 2.0</a></sub>
</div>
