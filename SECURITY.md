<div align="center">

<br />

<img src="Logo.png" alt="FAZA Player Logo" width="88" />

<h1>Security &amp; Privacy Policy</h1>

<p>
  <strong>FAZA Player</strong> (<code>apk.faza.go</code>) · <strong>v1.8 (BETA)</strong><br />
  <sub>Local-first media privacy, AES-256-GCM Private Vault, 10-band EQ &amp; Open Stream music, optional FAZA Browser default handler, offline FAZA Doc, zero ads, and transparent security practices.</sub>
</p>

<p>
  <img src="https://img.shields.io/badge/Privacy-Local--First-00BFA5?style=flat-square" alt="Local-First Privacy" />
  <img src="https://img.shields.io/badge/Private_Vault-AES--256--GCM-6366F1?style=flat-square" alt="AES-256-GCM Private Vault" />
  <img src="https://img.shields.io/badge/Ads_%26_Tracking-Zero-10B981?style=flat-square" alt="Zero Ads & Tracking" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-2563EB?style=flat-square" alt="Apache License 2.0" />
  <img src="https://img.shields.io/badge/Updated-December_22,_2026-1F2937?style=flat-square" alt="Updated December 22, 2026" />
</p>

</div>

---

| Field | Details |
| :--- | :--- |
| **Application** | FAZA Player (`apk.faza.go`) |
| **Current Supported Version** | `v1.8 (BETA)` |
| **Developer & Publisher** | Mr. Rajbir Singh · Gooin India Pvt. Ltd. |
| **License** | [Apache License, Version 2.0](LICENSE) |
| **Effective Date** | December 22, 2026 |
| **Online Privacy Policy** | [https://gooinindia.github.io/FAZA-Player/](https://gooinindia.github.io/FAZA-Player/) |

---

## 1. Supported Versions

Only the latest release receives active security, privacy, and stability patches:

| Version | Status | Recommendation |
| :--- | :---: | :--- |
| **`v1.8 (BETA)`** | :white_check_mark: **Supported** | Recommended current release |
| `< v1.7 (BETA)` | :x: Unsupported | Update via **Setting → About & Update → Check Update** |

---

## 2. Reporting a Security or Privacy Vulnerability

> [!IMPORTANT]
> Please **do not** disclose security vulnerabilities, crash exploits, encryption flaws, or secret leaks in public GitHub issues or social channels. Report them privately so we can investigate and ship a fix safely first.

1. **Email:** Send details to **[heyrajbir.me@gmail.com](mailto:heyrajbir.me@gmail.com)** with the subject line: `FAZA Player Security Report`.
2. **Include:**
   - Your **Android OS version** and **FAZA Player version**
   - Clear **steps to reproduce** the issue
   - Relevant **screenshots, logcat output, or proof-of-concept** (if applicable)
3. **Response Process:** We will acknowledge your report promptly, evaluate impact, prepare a fix for the next release, and coordinate disclosure once patched.

---

## 3. Privacy Commitment & Local-First Architecture

**Gooin India Pvt. Ltd.** ("we", "our", or "us") built **FAZA Player** as a local-first Android media player and productivity suite. The app requires **no account**, **no sign-in**, and **no personal profile upload**.

> [!NOTE]
> **Key Guarantee:** FAZA Player does **not** collect, upload, sell, rent, or share your videos, photos, music files, edits, scanned documents, Private Vault items, playback progress, bookmarks, playlists, or personal identity with third-party advertisers or data brokers.

### Data Stored Strictly On Your Device

All app state, encrypted vault items, and library metadata remain solely inside Android's private local storage (Room Database, DataStore, and sandboxed internal storage):

- **Playback Progress, Quick Search & NEW Tags:** Video URIs, titles, durations, last-played timestamps (for **Continue Playing** and the 5-second **Restart** control), and opened states for configurable `NEW` badges. Quick search runs purely in memory on-device.
- **Audio, Music EQ & Player Settings:** **FAZA Music** 10-band equalizer (`31 Hz–16 kHz`), 12 presets, Bass Boost, Virtualizer/3D Surround, Preamp (`-12 dB` to `+12 dB`), Stereo Balance (`L/R`), online source mode (`Open Stream` default or optional YouTube Music WebView), mini-player state, custom video timestamps, 5-band video EQ, optional Extra Volume preference, Tap & Swipe speed gesture toggle, `100%–300%` Pinch-to-Zoom settings, optional **Tap to Hide Playing UI** & landscape overlays, decoder mode (`Auto / HW / SW`), subtitle styling, Material You / Dynamic Color theme, and Break Timer settings.
- **FAZA Browser Local Data:** Preferred link mode (**Use FAZA Browser** / **Use Other Browser**), bookmarks, browsing history, ad/tracker block counts, and custom block rules remain strictly on-device.
- **Status Saver (WhatsApp & WhatsApp Business):** Separate persistable SAF folder URI permissions for WhatsApp and WhatsApp Business `.Statuses` folders. Saved statuses remain in your local gallery even when switching sources.
- **Photos, Resize Studio & Playlists:** Scanned device photo albums, local music playlists, and resized photos saved locally to `Pictures/FAZA Player/Resized Photos` (leaving originals untouched).
- **FAZA Doc Scanned Documents:** Captures, crops, filters, folders, and PDF/JPG exports live inside sandboxed app-private storage (`files/faza_doc` and temporary caches) and use scoped temporary `FileProvider` URIs only when you explicitly choose **Share**.
- **Calendar Cache:** Synced holiday snapshots are stored locally so tools work offline.
- **Local Profile & FAZA CRAZY Avatar:** Your selected **FAZA CRAZY** Material You vector emoji, tone palette, optional display name, or optional photo picked via Android Photo Picker inside the **Material You Emoji** sheet stays strictly on-device.

---

## 4. Private Vault Security Architecture

- **AES-256-GCM Chunked Encryption:** Every imported file is encrypted in authenticated 512 KB `AES-256-GCM` chunks using unique per-file Data Encryption Keys wrapped by a device-bound **Android Keystore** master key, with `SHA-256` integrity verification.
- **PIN, Randomized Keypad & Brute-Force Lockout:** Your 4-digit PIN and one-time 8-character Recovery Code (`XXXX-XXXX`) are stored solely as salted `PBKDF2-HMAC-SHA256` hashes (32-byte random salt)—never in plaintext. The randomized keypad mitigates shoulder-surfing, optional biometric unlock uses Android system APIs (`USE_BIOMETRIC` / legacy `USE_FINGERPRINT`), and 10 consecutive wrong attempts trigger a **24-hour lockout**.
- **Gallery, Recents & Auto-Lock Protection:** Originals are removed from public storage after verified encryption (with Android OS confirmation when required). Recents screenshot previews are disabled on Android 13+ (`setRecentsScreenshotEnabled(false)`), and the vault locks automatically when leaving the app.
- **No Cloud Backup — Uninstall Warning:** **Uninstalling FAZA Player, clearing app storage, or resetting Private Vault permanently deletes all encrypted files.** Always restore locked items before uninstalling or switching devices.

---

## 5. Secrets & Build Configuration Hygiene

- **No Hardcoded API Keys in Source Control:** Build-time credentials are injected via the Secrets Gradle Plugin from an untracked local `.env` file or secure CI/AI Studio Secrets panel into `BuildConfig`. Only uncommented placeholder names belong in `.env.example`.
- **Debug Token Exclusion:** `FIREBASE_APPCHECK_DEBUG_TOKEN` is explicitly listed in `secrets.ignoreList` in `app/build.gradle.kts` so local debug tokens are never bundled into release builds or exposed on GitHub.
- **Code & Manifest Security:** Release APK signing credentials are read strictly from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and never committed. Network requests use HTTPS with a dedicated `network_security_config`.

---

## 6. Android Permissions & Package Visibility

FAZA Player follows least-privilege access and declares only the permissions required in `AndroidManifest.xml`:

| Permission / Declaration | Purpose |
| :--- | :--- |
| `READ_MEDIA_VIDEO`, `READ_MEDIA_IMAGES`, `READ_MEDIA_AUDIO`, `READ_MEDIA_VISUAL_USER_SELECTED`, `READ_EXTERNAL_STORAGE` *(Android ≤ 12)* | Scan, organize, edit, resize, and play local video, photo, and audio folders on-device (individual picks also support zero-permission Android Photo Picker). |
| `VIEW` + `DEFAULT` + `BROWSABLE` (`http`, `https` on `MainActivity`) | Enables Android to list **FAZA Browser** as an optional default browser via `ROLE_BROWSER` only when the user opts in. All incoming URLs are strictly scheme-validated; selecting **Use Other Browser** delegates to the external default browser without redirect loops. |
| `<queries>` (`com.whatsapp`, `com.whatsapp.w4b`, `com.google.android.apps.youtube.music`, `http`, `https`) + SAF | Detect WhatsApp / WhatsApp Business for separate Status Saver SAF folder access, offer an optional shortcut to the official YouTube Music app from Safe Mode, and resolve external browsers safely without broad storage permissions. |
| `CAMERA` *(Optional — `android.hardware.camera` required=false)* | Requested only when you tap Camera Scan inside **FAZA Doc** to capture documents locally offline. |
| `USE_BIOMETRIC`, `USE_FINGERPRINT` *(Android ≤ 9)* | Optional fingerprint or face unlock for **Private Vault** (handled entirely by Android's secure biometric APIs). |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep offline and Open Stream music playing in the background with system media controls. |
| `POST_NOTIFICATIONS` | Optional Break Timer alerts, active playback notifications, and saved Resized Photo confirmations. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | **FAZA Browser** pages you visit, optional **FAZA Music** Open Stream / YouTube Music WebView sessions, official GitHub Release checks/downloads, optional public calendar holiday sync, Firebase App Check initialization, in-app Privacy Policy viewer, and external links you tap. |

---

## 7. Network Requests, WebView Safety & Third-Party Links

- **GitHub Releases API:** FAZA Player queries the read-only GitHub Releases API for `GOOININDIA/FAZA-Player`. Only standard HTTP metadata (IP address and app version in `User-Agent`) reaches GitHub; no personal data, Private Vault items, or media lists are sent.
- **Direct APK Downloads:** Requested update downloads use Android's `DownloadManager` directly from official GitHub Releases into **Downloads**.
- **Optional External APIs:** **Online Calendar Sync** transmits only the requested holiday calendar parameters—never personal media—with automatic offline fallback.
- **WebView Crash Protection & Safe Mode:** **FAZA Browser**, **YouTube Music WebView**, and the in-app Privacy viewer detect missing DRI render nodes (`/dev/dri/renderD128`) and virtual/headless renderers, falling back to Safe Mode / software rendering with deferred page loading, non-bound renderer priority, and `onRenderProcessGone` crash recovery.
- **FAZA Music Online Playback:** Defaults to native ExoPlayer **Open Stream** audio playback. When using optional **YouTube Music WebView**, no unofficial audio stream extraction or ad-bypassing is performed; users can switch back to Open Stream or launch the official YouTube Music app anytime.

---

## 8. Security Best Practices & Your Data Control

> [!TIP]
> **Verify Official Releases:** Install FAZA Player only from official [GitHub Releases](https://github.com/GOOININDIA/FAZA-Player/releases).

- **Delete Local Data Anytime:** Remove bookmarks, custom folders, Private Vault files, or your local profile photo directly inside FAZA Player.
- **Manage Permissions:** Adjust or revoke media, camera, and notification permissions anytime in *Android Settings → Apps → FAZA Player → Permissions*.
- **Complete Wipe:** Clearing app storage or uninstalling FAZA Player permanently removes all local databases, preferences, and encrypted Private Vault files.

---

## 9. Children's Privacy & Policy Updates

- **Children's Privacy:** FAZA Player does not knowingly collect personal information from children under 13 (or the minimum legal age in your jurisdiction). If a child has sent personal information via email support, contact us and we will delete it promptly.
- **Policy Updates:** Revisions are published in this file and at [https://gooinindia.github.io/FAZA-Player/](https://gooinindia.github.io/FAZA-Player/) with an updated Effective Date.

---

## 10. Contact & Legal References

- **Developer & Publisher:** Mr. Rajbir Singh · Gooin India Pvt. Ltd.
- **Security & Privacy Email:** [heyrajbir.me@gmail.com](mailto:heyrajbir.me@gmail.com)
- **Official Repository:** [https://github.com/GOOININDIA/FAZA-Player](https://github.com/GOOININDIA/FAZA-Player)
- **License:** [Apache License, Version 2.0](LICENSE)
- **In-App Access:** **Setting → About & Update → Privacy & Policy**, **Private Vault → Privacy & Policy**, & **License (Apache 2.0)**

---

<div align="center">
  <sub>© 2026 Gooin India Pvt. Ltd. · FAZA Player (<code>apk.faza.go</code>) · v1.8 (BETA) · Licensed under <a href="LICENSE">Apache License 2.0</a></sub>
</div>
