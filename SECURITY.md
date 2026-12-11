# Privacy & Security Policy — FAZA Player

> **Your media stays on your device.** This document outlines the official **Privacy Policy** and **Security Policy** for **FAZA Player**.

| Field | Details |
| :--- | :--- |
| **Application** | FAZA Player (`apk.faza.go`) |
| **Current Version** | v1.2 (BETA) |
| **Developer** | Mr. Rajbir Singh |
| **Company** | Gooin India Pvt. Ltd. |
| **Effective Date** | December 10, 2026 |
| **Online Privacy Policy** | [https://gooinindia.github.io/FAZA-Player/](https://gooinindia.github.io/FAZA-Player/) |

---

## 1. Overview & Privacy Commitment

**Gooin India Pvt. Ltd.** ("we", "our", or "us") built **FAZA Player** as a privacy-focused local video and audio media player for Android. We respect your privacy and design the application to work locally on your device without requiring user accounts, logins, or personal data collection.

> **Key Summary:** FAZA Player does **not** collect, upload, sell, rent, or share your videos, music files, playback history, bookmarks, or personal identity with third-party advertisers or data brokers.

---

## 2. Information Stored Locally on Your Device

To provide a smooth media playback experience, FAZA Player stores certain app preferences and library metadata strictly **on your device** (using Android local storage such as Room Database and DataStore):

- **Playback Progress & History:** Recently played video URIs, titles, durations, and last-played timestamps so you can resume watching right where you left off (including via the floating **Continue Playing** button).
- **Video Bookmarks & Notes:** Custom timestamps and labels you save inside videos.
- **Audio & Player Preferences:** Equalizer presets, bass boost settings, playback speed, decoder mode (Automatic / Hardware / Software), subtitle styling, overlay customization, theme mode, and Break Timer settings.
- **Custom Media Folders & Music Playlists:** Persistent folder access tokens granted via Android's Storage Access Framework (SAF) and local music playlists created inside the app.
- **Local Profile Customization:** Any display name or profile photo you optionally choose in the **Me** tab is stored exclusively on your device.

None of this locally stored information is transmitted to our servers.

---

## 3. Android Permissions & How They Are Used

FAZA Player requests only the permissions strictly required for its core features:

- **Video & Audio Media Access** (`READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`, `READ_MEDIA_VISUAL_USER_SELECTED`, and `READ_EXTERNAL_STORAGE` on Android 12 and earlier): Used exclusively to scan, list, and play local video and audio files stored on your device.
- **Foreground Media Playback Service** (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`): Used to continue playing local audio/music in the background and display Android system media controls.
- **Notifications** (`POST_NOTIFICATIONS`): Used for optional Break Timer eye-rest reminders and active media playback notification controls.
- **Internet & Network Status** (`INTERNET`, `ACCESS_NETWORK_STATE`): Used to check for official app updates from GitHub, download release APK files when you initiate a download, view the in-app Privacy Policy page, and open external links you tap.

---

## 4. Automatic App Updates & Network Requests

FAZA Player connects to the official GitHub repository ([github.com/GOOININDIA/FAZA-Player](https://github.com/GOOININDIA/FAZA-Player)) via the read-only GitHub Releases API to check whether a newer version of the app is available.

- Only standard HTTP request metadata (such as your IP address and the app's version string in the `User-Agent` header) is sent to GitHub's servers as part of normal web requests.
- No personal information, device identifiers, or media library contents are ever transmitted during update checks or APK downloads.
- When you choose to download an update, the APK file is downloaded directly from GitHub into your device's **Downloads** folder using Android's system `DownloadManager`.

---

## 5. Third-Party Services & External Links

FAZA Player does **not** display third-party advertisements and does **not** integrate invasive tracking SDKs. Certain optional shortcuts inside the app—such as opening **YouTube Music**, **GitHub Releases**, **Buy Me a Coffee**, or developer contact links (Gmail, Facebook, Instagram, Telegram)—will open external apps or websites in your browser.

Those external platforms operate independently and are governed by their own privacy policies. We encourage you to review the privacy policies of any third-party service you choose to visit.

---

## 6. Data Retention, Security & Your Control

Because your data remains locally on your device, you have full control over it at all times:

- **Clear History or Bookmarks:** You can delete bookmarks, saved folders, and your local profile photo directly inside FAZA Player.
- **Revoke Permissions:** You can modify or revoke media and notification permissions anytime in your Android device's *Settings → Apps → FAZA Player → Permissions*.
- **Complete Deletion:** Clearing the app's storage in Android Settings or uninstalling FAZA Player permanently deletes all locally stored app databases and preferences.
- **Official APK Verification:** Always download FAZA Player only from our official GitHub Releases page ([github.com/GOOININDIA/FAZA-Player/releases](https://github.com/GOOININDIA/FAZA-Player/releases)) to ensure you are installing an untampered, officially signed APK.

---

## 7. Supported Versions & Reporting Security Issues

### Supported Versions

| Version | Supported |
| :--- | :--- |
| `v1.2 (BETA)` | :white_check_mark: Supported |
| `< v1.2 (BETA)` | :x: Please update to the latest release |

### Reporting a Privacy or Security Vulnerability

If you discover a security vulnerability, crash affecting user safety, or privacy concern in **FAZA Player**, please report it responsibly **privately** rather than opening a public GitHub issue:

1. Email **[heyrajbir.me@gmail.com](mailto:heyrajbir.me@gmail.com)** with the subject line: `FAZA Player Security Report`.
2. Include your Android version, FAZA Player version, steps to reproduce, and any relevant screenshots or logs.
3. We will review your report promptly and work on a fix before public disclosure.

---

## 8. Children's Privacy

FAZA Player is a general-purpose offline media player and does not knowingly collect personal information from children under the age of 13 (or the minimum legal age in your country). If you believe a child has provided personal information to us directly (for example via email support), please contact us and we will promptly delete it.

---

## 9. Changes to This Policy

We may update this Privacy & Security Policy from time to time to reflect new features, Android platform updates, or legal requirements. Any updates will be published in this file and at [https://gooinindia.github.io/FAZA-Player/](https://gooinindia.github.io/FAZA-Player/) with a revised Effective Date. Continued use of FAZA Player after changes are posted constitutes acceptance of the updated policy.

---

## 10. Contact Us

If you have any questions, concerns, or requests regarding this Privacy & Security Policy or FAZA Player, please reach out to us:

- **Developer & Publisher:** Mr. Rajbir Singh • Gooin India Pvt. Ltd.
- **Email Support:** [heyrajbir.me@gmail.com](mailto:heyrajbir.me@gmail.com)
- **Official GitHub Repository:** [https://github.com/GOOININDIA/FAZA-Player](https://github.com/GOOININDIA/FAZA-Player)
- **In-App Privacy Viewer:** Open **Setting → About & Update → Privacy & Policy**

---

*© 2026 Gooin India Pvt. Ltd. All rights reserved. • FAZA Player (`apk.faza.go`)*
