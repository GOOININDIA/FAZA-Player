# Freefy Integration Report & Architecture (`FREEFY_INTEGRATION.md`)

**Date:** December 23, 2026  
**Target App:** FAZA Music (`apk.faza.go`, `v1.8 (BETA)`, `versionCode = 92`)  
**Source Investigated:** `https://freefy.app/`

---

## 1. Official Research Findings

Before writing any networking or streaming code, Freefy's public web presence and legal documentation were reviewed:

- **No Official Public API / SDK:** Freefy does **not** publish an official developer API, SDK, OpenAPI spec, OAuth app registration portal, or documented third-party audio streaming endpoint.
- **Consumer-Facing Platform:** Freefy operates as a consumer web service governed by its legal pages:
  - Website: `https://freefy.app/`
  - Terms of Service: `https://freefy.app/pages/terms-of-service/`
  - Privacy Policy: `http://freefy.app/pages/privacy-policy/`
  - Cookie Policy: `https://freefy.app/pages/cookies-policy`
  - Copyright Compliance Statement: `https://freefy.app/pages/copyright-compliance-statement`
  - Contact: `https://freefy.app/contact` (`hola@freefy.app`)
- **Compliance Decision:** To avoid violating Terms of Service, copyright obligations, or Play policy:
  - No private/undocumented endpoints were reverse-engineered or scraped.
  - No DRM, authentication, or advertisement protections were bypassed.
  - No unofficial YouTube extraction or WebView playback substitutes were added.
  - No fake streaming URLs or hardcoded credentials were introduced.

---

## 2. Implemented Architecture

FAZA Music now uses a decoupled provider abstraction so an officially authorized streaming backend (including Freefy if it launches a public API in the future) can be plugged in without rewriting playback or UI code:

```text
OnlineMusicProvider (contract)
 ├── AudiusOnlineMusicProvider (Active Default — wraps existing OnlineMusicRepository)
 └── FreefyMusicProvider       (Unavailable — honest status, zero scraping, HTTPS config ready)
           │
           ▼
   OnlineMusicDataManager
   (Provider registry, deduplication by ID & normalized title|artist, pagination support)
           │
           ▼
   FazaMusicViewModel
   (Media3 ExoPlayer, audio focus, becoming-noisy handling, 1-shot transient online retry)
           │
           ▼
   FAZA Music Native UI & FazaMusicSettingsScreen
   (Read-only Online Music Providers status card; all existing defaults preserved)
```

### Preserved Defaults (Zero Breaking Changes)
- **Offline mode** (`OfflineMusicRepository`), local scanning, folders, SAF, and local playback are completely untouched.
- **Default Online Music catalog** remains **Open Stream (Audius)** with full regional discovery (default country: **India / `IN`**).
- **All default settings** in `MusicSettings` (mode, region, audio quality, background playback, 10-band EQ) are unchanged.
- **Native playback features** already in place remain active: Media3 ExoPlayer, audio focus, Bluetooth/headset disconnect handling, lock-screen & notification controls (`MediaSession` + `Notification.MediaStyle`), shuffle/repeat, queue management, favorites, playlists, recently played, and 10-band EQ.
- **Transient stream recovery:** Added a 1-shot automatic retry (800 ms delay) in `FazaMusicViewModel.onPlayerError` when an online stream fails while network connectivity is available, resetting cleanly on `STATE_READY` or new track selection.

---

## 3. Future Authorized Freefy API Configuration

When Freefy publishes an official developer API and grants authorization for FAZA Music:

1. Store credentials securely via the **Secrets panel / `.env`** (never hardcode keys or tokens in Kotlin source or Gradle files).
2. Configure `FreefyConfig` with an **HTTPS-only** base URL and a runtime token provider:
   ```kotlin
   val freefyConfig = FreefyConfig(
       apiBaseUrl = BuildConfig.FREEFY_API_BASE_URL, // Must start with https://
       accessTokenProvider = { /* supply OAuth/API token at runtime */ },
       timeoutSeconds = 15L
   )
   ```
3. Implement the documented endpoints inside `FreefyMusicProvider` using the existing `httpClient`, then update `availability` to return `ProviderAvailability.Ready` once verified.
4. Register and select the provider via `OnlineMusicDataManager`.

> `FreefyConfig.normalizedBaseUrl` rejects non-HTTPS URLs automatically.

---

## 4. Created & Modified Files

### Created
- `app/src/main/java/com/example/music/provider/OnlineMusicProvider.kt` — Provider contract (`ProviderAvailability`, `ProviderSearchPage`, `OnlineMusicProvider`).
- `app/src/main/java/com/example/music/provider/FreefyMusicProvider.kt` — Compliant Freefy module (`FreefyConfig`, `FreefyMusicProvider`) returning explicit unavailable status with official legal links.
- `app/src/main/java/com/example/music/provider/AudiusOnlineMusicProvider.kt` — Adapter wrapping `OnlineMusicRepository` behind `OnlineMusicProvider` with pagination slicing and deduplication.
- `app/src/main/java/com/example/music/provider/OnlineMusicDataManager.kt` — Centralized provider registry, active provider delegation, and track deduplication.
- `FREEFY_INTEGRATION.md` — This documentation file.

### Modified
- `app/src/main/java/com/example/music/viewmodel/FazaMusicViewModel.kt` — Wired `OnlineMusicDataManager` (preserving Audius as active default), exposed read-only provider status fields, and added 1-shot transient retry for online playback errors.
- `app/src/main/java/com/example/music/ui/FazaMusicSettingsSheet.kt` — Added read-only **Online Music Providers** status card showing `Open Stream (Audius)` (`Active Default`) and `Freefy` (`No Public API`).
- `app/src/main/java/com/example/music/ui/FazaMusicScreen.kt` — Passed `activeOnlineProviderName` and `freefyStatusMessage` into `FazaMusicSettingsScreen`.

---

## 5. Release APK Build Status

A **signed** production Release APK could **not** be generated in this environment because release signing credentials are not configured:
- Missing: `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, and upload keystore file (`my-upload-key.jks`).
- Existing `signingConfigs` and `debug.keystore` were left untouched for security and upgrade compatibility.

To build a signed Release APK locally once your upload keystore is ready:
1. Provide `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` (and key alias if customized) in your local CI/environment secrets.
2. Run:
   ```bash
   ./gradlew :app:assembleRelease
   ```
3. Distribute the signed APK from `app/build/outputs/apk/release/`.
