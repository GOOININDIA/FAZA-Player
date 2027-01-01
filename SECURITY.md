<div align="center">

<br />

<img src="Logo.png" alt="FAZA Player Logo" width="88" />

<h1>Security &amp; Privacy Policy</h1>

<p>
  <strong>FAZA Player</strong> (<code>apk.faza.go</code>) · <strong>v1.0.0</strong><br />
  <sub>Local-first media privacy, FAZA Ai BYOK AES-256-GCM local Key Vault, zero Firebase SDKs, zero debug logging, server-free Profile &amp; DOB backup, AES-256-GCM Private Vault, Audius open-source music, and transparent security practices.</sub>
</p>

<p>
  <img src="https://img.shields.io/badge/Privacy-Local--First-00BFA5?style=flat-square" alt="Local-First Privacy" />
  <img src="https://img.shields.io/badge/Private_Vault_%26_AI_Keys-AES--256--GCM-6366F1?style=flat-square" alt="AES-256-GCM Encryption" />
  <img src="https://img.shields.io/badge/Firebase_%26_Debug_Logs-Zero-10B981?style=flat-square" alt="Zero Firebase & Debug Logs" />
  <img src="https://img.shields.io/badge/License-Apache_2.0-2563EB?style=flat-square" alt="Apache License 2.0" />
  <img src="https://img.shields.io/badge/Updated-January_1,_2027-1F2937?style=flat-square" alt="Updated January 1, 2027" />
</p>

</div>

---

| Field | Details |
| :--- | :--- |
| **Application** | FAZA Player (`apk.faza.go`) |
| **Current Supported Version** | `v1.0.0` (Build `100`) |
| **Developer & Publisher** | Mr. Rajbir Singh · Gooin India Pvt. Ltd. |
| **License** | [Apache License, Version 2.0](LICENSE) |
| **Effective Date** | January 1, 2027 |
| **Online Privacy Policy** | [https://gooinindia.github.io/FAZA-Player/](https://gooinindia.github.io/FAZA-Player/) |

---

## 1. Supported Versions

Only the latest release receives active security, privacy, and stability patches:

| Version | Status | Recommendation |
| :--- | :---: | :--- |
| **`v1.0.0`** | :white_check_mark: **Supported** | Recommended current release |
| `< v1.0.0` | :x: Unsupported | Update via **Setting → About & Update → Check Update** |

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

**Gooin India Pvt. Ltd.** ("we", "our", or "us") built **FAZA Player** as a local-first Android media player and productivity suite. The app requires **no account**, **no sign-in**, and **no developer-operated backend server** for your media, calculations, or profile data.

> [!NOTE]
> **Key Guarantee:** FAZA Player does **not** collect, upload, sell, rent, or share your videos, photos, music files, Date of Birth (DOB), display name, EMI calculations, edits, scanned documents, Private Vault items, playback progress, bookmarks, playlists, or personal identity with advertisers or data brokers.

### Data Stored Strictly On Your Device

- **FAZA Ai BYOK Key Vault & Chat History:** User-entered API keys for ChatGPT (OpenAI), Gemini (Google), Claude (Anthropic), or Custom OpenAI-compatible endpoints are encrypted strictly on-device with **Android Keystore AES-256-GCM** and exposed in UI only in masked form. Conversation history lives locally inside Room Database.
- **Profile Setting, Name & DOB (Server-Free):** Your display name, Date of Birth, permanent DOB modification counter (maximum **5 changes**, locked at `5/5`), and last celebrated birthday year live exclusively in local DataStore.
- **DOB / Profile Device Backup & Integrity:** Android Auto Backup and Device-to-Device Transfer (`backup_rules.xml` / `data_extraction_rules.xml`) preserve DataStore preferences (including Name, DOB, and change counter) without any FAZA server, while keeping `private_vault` strictly excluded. Manual backups exported from **Setting → Profile Setting** (`faza_profile_backup.json`) include a `SHA-256` integrity checksum and merge the change counter monotonically (`maxOf(current, restored)`) so older backups cannot reset the 5-change limit.
- **Local Avatar & List Stats (Me Tab):** Your **FAZA CRAZY** Material You vector emoji, tone palette, optional Photo Picker avatar, and clean list-view stats (**Play Time**, **Watched**, and **Folders**) stay on-device.
- **Playback Progress, Quick Search & NEW Tags:** Video URIs, titles, durations, last-played timestamps (for **Continue Playing** and the 5-second **Restart** control), custom bookmarks, and `NEW` badge states.
- **Audio, Music EQ & Player Settings:** **FAZA Music** 10-band equalizer (`31 Hz–16 kHz`), 12 presets, Bass Boost, Virtualizer/3D Surround, Preamp (`-12 dB` to `+12 dB`), Stereo Balance (`L/R`), mini-player state, playlists, favorites, 5-band video EQ, optional Extra Volume, Tap & Swipe speed gesture, `100%–300%` Pinch-to-Zoom, optional **Tap to Hide Playing UI** & landscape overlays, decoder mode (`Auto / HW / SW`), subtitle styling, theme, and Break Timer settings.
- **FAZA EMI Suite:** Standard EMI, IRR Rate EMI, and Flat / Reducing Balance calculations run 100% offline. PDF exports are saved locally to `Downloads/FAZA EMI` only on user action.
- **FAZA GPRS Captures:** Geo-tagged photos, templates, and optional location history stay local on your device and can be paused anytime in **FAZA GPRS Settings**.
- **FAZA Browser Local Data:** Preferred link mode (**Use FAZA Browser** / **Use Other Browser**), bookmarks, browsing history, ad/tracker block counts, and custom block rules remain strictly on-device.
- **Status Saver, Photos, Resize & FAZA Doc:** Separate SAF folder permissions for WhatsApp and WhatsApp Business `.Statuses`, resized images saved to `Pictures/FAZA Player/Resized Photos`, and multi-page scans inside sandboxed `files/faza_doc` shared only via scoped temporary `FileProvider` URIs.

---

## 4. Private Vault Security Architecture

- **AES-256-GCM Chunked Encryption:** Every imported file is encrypted in authenticated 512 KB `AES-256-GCM` chunks using unique per-file Data Encryption Keys wrapped by a device-bound **Android Keystore** master key, with `SHA-256` integrity verification.
- **Refreshed PIN UI & Brute-Force Lockout:** Your 4-digit PIN (entered on the redesigned anti-shoulder-surfing keypad) and one-time 8-character Recovery Code (`XXXX-XXXX`) are stored solely as salted `PBKDF2-HMAC-SHA256` hashes (32-byte random salt)—never in plaintext. Optional biometric unlock uses Android system APIs (`USE_BIOMETRIC` / legacy `USE_FINGERPRINT`), and 10 consecutive wrong attempts trigger a **24-hour lockout**.
- **Gallery, Recents & Auto-Lock Protection:** Originals are removed from public storage after verified encryption (with Android OS confirmation when required). Recents screenshot previews are disabled on Android 13+ (`setRecentsScreenshotEnabled(false)`), and the vault locks automatically when leaving the app.
- **Strictly Excluded from Device Backups:** Both `backup_rules.xml` and `data_extraction_rules.xml` explicitly exclude `private_vault` and `private_vault/`. Uninstalling FAZA Player, clearing app storage, or resetting Private Vault permanently deletes all encrypted files — always restore locked items first.

---

## 5. Secrets, Zero Firebase & Debug Logging Hygiene

- **Zero Firebase SDKs:** Firebase App Check, Google Services, and `google-services.json` have been completely removed from the project and build graph.
- **Strict `.gitignore` Secrets Exclusion:** All `.env`, `**/.env`, `.env.*`, `.env.local`, `.env.example`, `secrets.properties`, `*.secret(s)`, `secret*.json`, `*.token`, `*.keystore`, `*.jks`, `*.p12`, `*.pfx`, `*.pem`, `*.key`, `debug.keystore*`, `keystore.properties`, `signing.properties`, `google-services.json`, `service-account*.json`, and `*credentials*.json` files are ignored with zero negation rules so secrets are never pushed to GitHub.
- **Zero Runtime Debug Logging & R8 Stripping:** Runtime `android.util.Log` debugging calls have been removed across `app/src/main`, and `app/proguard-rules.pro` includes `-assumenosideeffects class android.util.Log { ... }` to strip any log calls from minified release builds.
- **FAZA Ai BYOK Local Encryption & Release Signing:** User-supplied AI API keys are never hardcoded or logged — they are stored solely in **Android Keystore AES-256-GCM** encrypted local storage. Release APK signing credentials are read strictly from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`), and network requests use HTTPS with a dedicated `network_security_config`.

---

## 6. Android Permissions & Package Visibility

FAZA Player follows least-privilege access and declares only the permissions required in `AndroidManifest.xml`:

| Permission / Declaration | Purpose |
| :--- | :--- |
| `READ_MEDIA_VIDEO`, `READ_MEDIA_IMAGES`, `READ_MEDIA_AUDIO`, `READ_MEDIA_VISUAL_USER_SELECTED`, `READ_EXTERNAL_STORAGE` *(Android ≤ 12)* | Scan, organize, edit, resize, and play local video, photo, and audio folders on-device (individual picks also support zero-permission Android Photo Picker / SAF). |
| `CAMERA` *(Optional — `android.hardware.camera` required=false)* | Requested only when capturing document scans in **FAZA Doc** or geo-tagged photos in **FAZA GPRS**. Processed locally offline. |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` *(Optional — `android.hardware.location.gps` required=false)* | Requested only when using **FAZA GPRS** for live GPS stamping, map display, or coordinate exploration. No background tracking. |
| `USE_BIOMETRIC`, `USE_FINGERPRINT` *(Android ≤ 9)* | Optional fingerprint or face unlock for **Private Vault** (handled entirely by Android's secure biometric APIs). |
| `VIEW` + `DEFAULT` + `BROWSABLE` (`http`, `https` on `MainActivity`) | Enables Android to list **FAZA Browser** as an optional default browser via `ROLE_BROWSER` only when the user opts in. All incoming URLs are strictly scheme-validated. |
| `<queries>` (`com.whatsapp`, `com.whatsapp.w4b`, `geo`, `http`, `https`, `SEND`) + SAF | Detect WhatsApp / WhatsApp Business for Status Saver SAF folder access, resolve external maps/browsers, and support Android Share Sheet without broad storage permissions. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Keep active background transfer and sync tasks running reliably. |
| `POST_NOTIFICATIONS` | Optional Break Timer alerts, active playback notifications, and saved file confirmations. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Direct **FAZA Ai** HTTPS requests to the user's chosen provider, keyless **Audius** open-source online music streaming, **LRCLIB** synced lyrics, **FAZA Browser** pages you visit, **FAZA GPRS** map tiles/geocoding/weather, optional public calendar holiday sync, official GitHub Release checks/downloads, in-app Privacy Policy viewer, and external links you tap. |

---

## 7. Network Requests, FAZA Ai (BYOK), Open-Source Music & WebView Safety

- **FAZA Ai Direct Provider Requests (BYOK):** Prompts and your locally decrypted API key are sent directly over HTTPS only to the AI provider you selected (OpenAI, Google Gemini, Anthropic Claude, or Custom OpenAI-compatible URL). Zero developer proxy servers or Firebase endpoints are involved.
- **Audius Open-Source Music (`api.audius.co/v1`):** Streams independent and open-source music via the public, keyless Audius REST API v1 (with fallback to `discoveryprovider.audius.co/v1`), direct HTTPS ExoPlayer playback with cross-protocol redirect support, and in-memory TTL caching. No account login or API key is used.
- **LRCLIB Synced Lyrics (`lrclib.net`):** Requests synced lyrics over HTTPS using only track title, artist, and duration metadata.
- **GitHub Releases API:** Read-only checks against `GOOININDIA/FAZA-Player` send only standard HTTP metadata (IP address and app version in `User-Agent`). Requested APK downloads use Android `DownloadManager` directly into **Downloads**. Full untruncated release notes display inside the redesigned **Update Available** popup and **What's New** dialog.
- **FAZA GPRS & Online Calendar:** Send only requested map tile coordinates, lookup parameters, or holiday calendar requests over HTTPS with offline fallback.
- **WebView Crash Protection & Safe Mode:** **FAZA Browser** and the in-app Privacy viewer detect missing DRI render nodes and virtual/headless renderers, falling back to software rendering with deferred page loading and `onRenderProcessGone` crash recovery.

---

## 8. Security Best Practices & Your Data Control

> [!TIP]
> **Verify Official Releases:** Install FAZA Player only from official [GitHub Releases](https://github.com/GOOININDIA/FAZA-Player/releases).

- **Manage Profile & DOB Backups:** Update Name/DOB (within the 5-change DOB limit) and export/restore `SHA-256`-verified JSON backups anytime inside *Setting → Profile Setting*.
- **Manage Permissions:** Adjust or revoke media, camera, location, and notification permissions anytime in *Android Settings → Apps → FAZA Player → Permissions*.
- **Complete Wipe:** Clearing app storage or uninstalling FAZA Player permanently removes all local databases, preferences, and encrypted Private Vault files.

---

## 9. Children's Privacy & Policy Updates

- **Children's Privacy:** FAZA Player does not knowingly collect personal information from children under 13 (or the minimum legal age in your jurisdiction). Name and DOB remain strictly on-device and are never transmitted to our servers.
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
  <sub>© 2027 Gooin India Pvt. Ltd. · FAZA Player (<code>apk.faza.go</code>) · v1.0.0 · Licensed under <a href="LICENSE">Apache License 2.0</a></sub>
</div>
