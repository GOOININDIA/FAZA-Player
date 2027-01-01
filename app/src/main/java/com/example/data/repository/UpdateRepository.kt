package com.example.data.repository

import com.example.BuildConfig
import com.example.data.model.GitHubReleaseEntry
import com.example.data.model.ReleaseHighlight
import com.example.data.model.UpdateInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

class UpdateRepository {

    companion object {
        const val GITHUB_OWNER = "GOOININDIA"
        const val GITHUB_REPO = "FAZA-Player"
        const val GITHUB_REPO_SLUG = "$GITHUB_OWNER/$GITHUB_REPO"
        const val OFFICIAL_GITHUB_REPO = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
        const val OFFICIAL_GITHUB_RELEASES = "$OFFICIAL_GITHUB_REPO/releases"
        const val OFFICIAL_GITHUB_LATEST_RELEASE = "$OFFICIAL_GITHUB_REPO/releases/latest"

        private const val RELEASES_LIST_API =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=10"
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
        private const val REPO_CONTENTS_API =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/contents"

        const val CURRENT_RELEASE_DATE = "January 1, 2027"
        const val CHANGELOG_RANGE_LABEL = "v1.9 (BETA) → v1.0.0"

        val currentVersionHighlights: List<ReleaseHighlight> = listOf(
            ReleaseHighlight(
                title = "FAZA Ai Assistant in Work Tab (BYOK)",
                description = "Added FAZA Ai inside the Work tab featuring an animated iridescent cloud emblem and a clean setup gate. Add your own API key from ChatGPT (OpenAI), Gemini (Google), Claude (Anthropic), or any Custom OpenAI-compatible API—keys are encrypted locally on-device with Android Keystore AES-256-GCM. Includes streaming SSE chat, capability modes, local conversation history, stop/retry/copy controls, and full-screen studio view.",
                category = "FAZA Ai"
            ),
            ReleaseHighlight(
                title = "Redesigned What's New & Update Available Popups",
                description = "Redesigned both the What's New section and the New Update Available popup with the animated iridescent cloud emblem header, full untruncated scrollable release notes (zero hidden or ellipsized text), clear version/date/APK metadata chips, live in-app download progress states, and accessible 48dp action controls.",
                category = "UI Redesign"
            ),
            ReleaseHighlight(
                title = "Firebase Removed, Zero Debug Logging & Secrets Hygiene",
                description = "Completely removed Firebase SDKs, App Check, and Google Services configuration for a cleaner local-first architecture. Removed runtime android.util.Log debugging calls across the app, added R8 release log stripping (-assumenosideeffects) in proguard-rules.pro, and hardened .gitignore to exclude .env files, keystores, and credentials from GitHub pushes.",
                category = "Security & Fixes"
            ),
            ReleaseHighlight(
                title = "Profile List Stats & UI/Text Contrast Fixes",
                description = "Updated the Profile (Me) tab to display Play Time, Watched, and Folders clearly in a clean list layout. Improved text wrapping and light-mode contrast across screens and option borders, refined the launch intro palette, streamlined Home and Profile top bars, and fixed the duplicate \"vv\" version prefix in Settings.",
                category = "UI & Fixes"
            ),
            ReleaseHighlight(
                title = "Open-Source Online Music (Audius) & LRCLIB Lyrics",
                description = "Stream trending songs, playlists, artists, and search results directly via the keyless public Audius REST API v1 with synced LRCLIB lyrics, 10-band Audio Equalizer, ExoPlayer redirect support, and a persistent mini-player with clear (X) control.",
                category = "Music"
            ),
            ReleaseHighlight(
                title = "FAZA EMI Calculator Suite",
                description = "Standard EMI, IRR Rate EMI, and Flat / Reducing Balance calculators under Work → Smart Utilities with live Indian Rupee (₹) calculations, monthly amortization schedules, share, copy, and PDF export to Downloads/FAZA EMI.",
                category = "Smart Utilities"
            ),
            ReleaseHighlight(
                title = "FAZA GPRS — GPS Map Camera",
                description = "Capture location-stamped photos with live coordinates, map overlays, customizable templates, interactive Map Explorer, and pausable location history inside the Work tab.",
                category = "Tools"
            ),
            ReleaseHighlight(
                title = "Profile Setting, 5-Change DOB Limit & Birthday Wishes",
                description = "Edit Display Name, Date of Birth (Material 3 Date Picker with strict permanent 5-change limit), and SHA-256-verified local JSON Backup/Restore under Setting → Profile Setting, plus automatic yearly Material 3 birthday celebration overlays.",
                category = "Profile"
            ),
            ReleaseHighlight(
                title = "Private Vault, Playing UI & v1.0.0 Documentation",
                description = "AES-256-GCM chunked Private Vault with refreshed PIN UI (excluded from backups), 100%–300% pinch zoom, Tap-to-Hide Playing UI, 0.5×–5.0× speed gestures, updated Application Guide, interactive Playing UI Guide, redesigned README.md, Privacy Policy (index.html), and SECURITY.md for v1.0.0 (Build 100).",
                category = "Docs & Policy"
            )
        )

        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0L) return ""
            val kb = 1024.0
            val mb = kb * 1024.0
            return when {
                bytes >= mb -> String.format(java.util.Locale.US, "%.1f MB", bytes / mb)
                bytes >= kb -> String.format(java.util.Locale.US, "%.0f KB", bytes / kb)
                else -> "$bytes B"
            }
        }

        fun formatVersionLabel(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            return if (trimmed.startsWith("v", ignoreCase = true)) trimmed else "v$trimmed"
        }

        fun isTrustedGitHubAssetUrl(url: String): Boolean {
            val trimmed = url.trim()
            return trimmed.startsWith("https://github.com/$GITHUB_OWNER/", ignoreCase = true) ||
                trimmed.startsWith("https://raw.githubusercontent.com/$GITHUB_OWNER/", ignoreCase = true)
        }

        fun isPreReleaseTag(version: String): Boolean {
            val lower = version.lowercase(java.util.Locale.US)
            return lower.contains("beta") ||
                lower.contains("alpha") ||
                lower.contains("rc") ||
                lower.contains("pre") ||
                lower.contains("preview")
        }
    }

    private sealed interface GitHubFetchResult<out T> {
        data class Ok<T>(val value: T) : GitHubFetchResult<T>
        data object NotFound : GitHubFetchResult<Nothing>
        data class Failed(val message: String) : GitHubFetchResult<Nothing>
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    suspend fun checkForUpdates(): UpdateInfo = withContext(Dispatchers.IO) {
        val currentName = BuildConfig.VERSION_NAME
        val currentCode = BuildConfig.VERSION_CODE
        val checkedAt = System.currentTimeMillis()

        try {
            var lastErrorMessage: String? = null

            // 1. Fetch the official Latest release from GitHub (/releases/latest) first.
            // If the repository only has pre-releases (404), fall back to the single newest release.
            val latestResult = fetchSingleLatestRelease(currentName)
            val resolvedLatest = when (latestResult) {
                is GitHubFetchResult.Ok -> latestResult.value
                is GitHubFetchResult.NotFound -> null
                is GitHubFetchResult.Failed -> {
                    lastErrorMessage = latestResult.message
                    null
                }
            } ?: run {
                val listResult = fetchGitHubReleases(currentName)
                val releases = when (listResult) {
                    is GitHubFetchResult.Ok -> listResult.value
                    is GitHubFetchResult.NotFound -> emptyList()
                    is GitHubFetchResult.Failed -> {
                        lastErrorMessage = lastErrorMessage ?: listResult.message
                        emptyList()
                    }
                }
                val runningPreRelease = isPreReleaseTag(currentName)
                val eligiblePool = if (runningPreRelease) {
                    releases
                } else {
                    releases.filter { !it.isPreRelease }.ifEmpty { releases }
                }
                eligiblePool.maxWithOrNull { a, b ->
                    compareSemanticVersions(a.versionName, b.versionName)
                }
            }

            if (resolvedLatest != null) {
                val isNewer = compareSemanticVersions(resolvedLatest.versionName, currentName) > 0
                val latestLabel = formatVersionLabel(resolvedLatest.versionName)
                val currentLabel = formatVersionLabel(currentName)
                return@withContext UpdateInfo(
                    currentVersionName = currentName,
                    currentVersionCode = currentCode,
                    latestVersionName = resolvedLatest.versionName,
                    releaseTitle = resolvedLatest.title,
                    releaseDate = resolvedLatest.releaseDate,
                    releaseNotes = resolvedLatest.releaseNotes,
                    releaseUrl = resolvedLatest.releaseUrl,
                    apkAssetName = resolvedLatest.apkAssetName,
                    apkDownloadUrl = resolvedLatest.apkDownloadUrl,
                    apkSizeBytes = resolvedLatest.apkSizeBytes,
                    isUpdateAvailable = isNewer,
                    isError = false,
                    statusMessage = if (isNewer) {
                        "New GitHub release $latestLabel is available!"
                    } else {
                        "You are running the latest GitHub release ($currentLabel)."
                    },
                    repositoryName = GITHUB_REPO_SLUG,
                    lastCheckedMillis = checkedAt,
                    recentReleases = listOf(resolvedLatest)
                )
            }

            // 2. Fallback: check repository root for pushed FAZA-Player-v*.apk files
            val repoApkResult = fetchLatestApkFromRepoContents(currentName)
            val repoApkEntry = when (repoApkResult) {
                is GitHubFetchResult.Ok -> repoApkResult.value
                is GitHubFetchResult.NotFound -> null
                is GitHubFetchResult.Failed -> {
                    lastErrorMessage = lastErrorMessage ?: repoApkResult.message
                    null
                }
            }
            if (repoApkEntry != null) {
                val isNewer = compareSemanticVersions(repoApkEntry.versionName, currentName) > 0
                val latestLabel = formatVersionLabel(repoApkEntry.versionName)
                val currentLabel = formatVersionLabel(currentName)
                return@withContext UpdateInfo(
                    currentVersionName = currentName,
                    currentVersionCode = currentCode,
                    latestVersionName = repoApkEntry.versionName,
                    releaseTitle = repoApkEntry.title,
                    releaseDate = repoApkEntry.releaseDate,
                    releaseNotes = repoApkEntry.releaseNotes,
                    releaseUrl = repoApkEntry.releaseUrl,
                    apkAssetName = repoApkEntry.apkAssetName,
                    apkDownloadUrl = repoApkEntry.apkDownloadUrl,
                    apkSizeBytes = repoApkEntry.apkSizeBytes,
                    isUpdateAvailable = isNewer,
                    isError = false,
                    statusMessage = if (isNewer) {
                        "New APK build $latestLabel is available on GitHub!"
                    } else {
                        "You are up to date with the latest build on GitHub ($currentLabel)."
                    },
                    repositoryName = GITHUB_REPO_SLUG,
                    lastCheckedMillis = checkedAt,
                    recentReleases = listOf(repoApkEntry)
                )
            }

            val currentLabel = formatVersionLabel(currentName)
            val errMsg = lastErrorMessage
            if (errMsg != null) {
                return@withContext UpdateInfo(
                    currentVersionName = currentName,
                    currentVersionCode = currentCode,
                    latestVersionName = currentName,
                    releaseTitle = "FAZA Player $currentLabel",
                    releaseDate = CURRENT_RELEASE_DATE,
                    releaseNotes = currentVersionHighlights.joinToString("\n") { "• ${it.title}: ${it.description}" },
                    releaseUrl = OFFICIAL_GITHUB_LATEST_RELEASE,
                    isUpdateAvailable = false,
                    isError = true,
                    statusMessage = errMsg,
                    repositoryName = GITHUB_REPO_SLUG,
                    lastCheckedMillis = checkedAt
                )
            }

            // 3. Repository reachable, no published releases yet
            UpdateInfo(
                currentVersionName = currentName,
                currentVersionCode = currentCode,
                latestVersionName = currentName,
                releaseTitle = "FAZA Player $currentLabel",
                releaseDate = CURRENT_RELEASE_DATE,
                releaseNotes = currentVersionHighlights.joinToString("\n") { "• ${it.title}: ${it.description}" },
                releaseUrl = OFFICIAL_GITHUB_LATEST_RELEASE,
                isUpdateAvailable = false,
                isError = false,
                statusMessage = "You are up to date with FAZA Player $currentLabel. No newer GitHub release is published yet.",
                repositoryName = GITHUB_REPO_SLUG,
                lastCheckedMillis = checkedAt
            )
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            val currentLabel = formatVersionLabel(currentName)
            UpdateInfo(
                currentVersionName = currentName,
                currentVersionCode = currentCode,
                latestVersionName = currentName,
                releaseTitle = "FAZA Player $currentLabel",
                releaseDate = CURRENT_RELEASE_DATE,
                releaseNotes = currentVersionHighlights.joinToString("\n") { "• ${it.title}: ${it.description}" },
                releaseUrl = OFFICIAL_GITHUB_LATEST_RELEASE,
                isUpdateAvailable = false,
                isError = true,
                statusMessage = mapNetworkError(e),
                repositoryName = GITHUB_REPO_SLUG,
                lastCheckedMillis = checkedAt
            )
        }
    }

    private fun mapHttpFailure(code: Int): String = when (code) {
        403, 429 -> "GitHub API rate limit reached. Please wait a bit and try again."
        in 500..599 -> "GitHub servers are temporarily unavailable (HTTP $code). Please retry shortly."
        else -> "Could not check GitHub updates (HTTP $code)."
    }

    private fun mapNetworkError(error: Throwable): String = when (error) {
        is SocketTimeoutException -> "Connection to GitHub timed out. Check your internet speed and try again."
        is UnknownHostException -> "No internet connection or GitHub is unreachable."
        is SSLException -> "Secure connection (SSL) to GitHub failed. Check device date/time or network."
        is IOException -> "Network error while contacting GitHub. Check your connection and try again."
        else -> "Could not reach GitHub right now. Check your internet connection and try again."
    }

    private fun buildGitHubRequest(url: String, currentName: String): Request {
        return Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "FAZA-Player-Android/$currentName")
            .build()
    }

    private fun fetchGitHubReleases(currentName: String): GitHubFetchResult<List<GitHubReleaseEntry>> {
        val request = buildGitHubRequest(RELEASES_LIST_API, currentName)
        return try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> GitHubFetchResult.NotFound
                    !response.isSuccessful -> GitHubFetchResult.Failed(mapHttpFailure(response.code))
                    else -> {
                        val body = response.body?.string().orEmpty()
                        if (body.isBlank()) return GitHubFetchResult.NotFound
                        val array = JSONArray(body)
                        val result = mutableListOf<GitHubReleaseEntry>()
                        for (i in 0 until array.length()) {
                            val obj = array.optJSONObject(i) ?: continue
                            if (obj.optBoolean("draft", false)) continue
                            parseReleaseObject(obj, currentName)?.let(result::add)
                        }
                        GitHubFetchResult.Ok(result)
                    }
                }
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            GitHubFetchResult.Failed(mapNetworkError(e))
        }
    }

    private fun fetchSingleLatestRelease(currentName: String): GitHubFetchResult<GitHubReleaseEntry?> {
        val request = buildGitHubRequest(LATEST_RELEASE_API, currentName)
        return try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> GitHubFetchResult.NotFound
                    !response.isSuccessful -> GitHubFetchResult.Failed(mapHttpFailure(response.code))
                    else -> {
                        val body = response.body?.string().orEmpty()
                        if (body.isBlank()) return GitHubFetchResult.NotFound
                        GitHubFetchResult.Ok(parseReleaseObject(JSONObject(body), currentName))
                    }
                }
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            GitHubFetchResult.Failed(mapNetworkError(e))
        }
    }

    private fun parseReleaseObject(json: JSONObject, fallbackVersion: String): GitHubReleaseEntry? {
        val rawTag = json.optString("tag_name", "").trim()
        val isPreRelease = json.optBoolean("prerelease", false)
        val cleanedTag = rawTag.removePrefix("v").removePrefix("V").trim()
        val versionName = when {
            cleanedTag.isNotBlank() && isPreRelease && !isPreReleaseTag(cleanedTag) -> "$cleanedTag (BETA)"
            cleanedTag.isNotBlank() -> cleanedTag
            else -> fallbackVersion
        }
        val title = json.optString("name", "").trim().ifBlank { "FAZA Player ${formatVersionLabel(versionName)}" }
        val htmlUrl = sanitizeGitHubUrl(json.optString("html_url", ""), OFFICIAL_GITHUB_RELEASES)
        val published = json.optString("published_at", "").take(10).ifBlank { CURRENT_RELEASE_DATE }
        val notes = json.optString("body", "").trim().ifBlank {
            "Performance improvements, stability fixes, and refined playback controls."
        }

        // Locate the best Android APK asset attached to the GitHub Release
        var apkAssetName: String? = null
        var apkDownloadUrl: String? = null
        var apkSizeBytes = 0L

        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "").trim()
                val downloadUrl = asset.optString("browser_download_url", "").trim()
                if (assetName.endsWith(".apk", ignoreCase = true) &&
                    !assetName.contains("debug", ignoreCase = true) &&
                    isTrustedGitHubDownloadUrl(downloadUrl)
                ) {
                    apkAssetName = assetName
                    apkDownloadUrl = downloadUrl
                    apkSizeBytes = asset.optLong("size", 0L)
                    // Prefer release-signed or universal FAZA-Player APK if multiple APKs are attached
                    if (assetName.contains("release", ignoreCase = true) ||
                        assetName.contains("faza", ignoreCase = true)
                    ) {
                        break
                    }
                }
            }
        }

        return GitHubReleaseEntry(
            versionName = versionName,
            title = title,
            releaseDate = published,
            releaseNotes = notes,
            releaseUrl = htmlUrl,
            apkAssetName = apkAssetName,
            apkDownloadUrl = apkDownloadUrl,
            apkSizeBytes = apkSizeBytes,
            isPreRelease = isPreRelease
        )
    }

    private fun fetchLatestApkFromRepoContents(currentName: String): GitHubFetchResult<GitHubReleaseEntry?> {
        val request = buildGitHubRequest(REPO_CONTENTS_API, currentName)
        return try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> GitHubFetchResult.NotFound
                    !response.isSuccessful -> GitHubFetchResult.Failed(mapHttpFailure(response.code))
                    else -> {
                        val body = response.body?.string().orEmpty()
                        if (body.isBlank()) return GitHubFetchResult.NotFound
                        val items = JSONArray(body)

                        var bestEntry: GitHubReleaseEntry? = null
                        for (i in 0 until items.length()) {
                            val item = items.optJSONObject(i) ?: continue
                            if (item.optString("type") != "file") continue
                            val name = item.optString("name", "").trim()
                            if (!name.endsWith(".apk", ignoreCase = true) ||
                                name.contains("debug", ignoreCase = true)
                            ) continue

                            val extractedVersion = extractVersionFromApkName(name) ?: continue
                            val htmlUrl = sanitizeGitHubUrl(item.optString("html_url", ""), OFFICIAL_GITHUB_REPO)
                            val rawDownloadUrl = item.optString("download_url", "").trim()
                            val safeDownloadUrl = if (isTrustedGitHubDownloadUrl(rawDownloadUrl)) rawDownloadUrl else htmlUrl
                            val sizeBytes = item.optLong("size", 0L)

                            val candidate = GitHubReleaseEntry(
                                versionName = extractedVersion,
                                title = "FAZA Player v$extractedVersion (GitHub APK)",
                                releaseDate = CURRENT_RELEASE_DATE,
                                releaseNotes = "Official APK build published in the $GITHUB_REPO_SLUG GitHub repository.",
                                releaseUrl = htmlUrl,
                                apkAssetName = name,
                                apkDownloadUrl = safeDownloadUrl,
                                apkSizeBytes = sizeBytes,
                                isPreRelease = false
                            )

                            if (bestEntry == null ||
                                compareSemanticVersions(candidate.versionName, bestEntry.versionName) > 0
                            ) {
                                bestEntry = candidate
                            }
                        }
                        GitHubFetchResult.Ok(bestEntry)
                    }
                }
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            GitHubFetchResult.Failed(mapNetworkError(e))
        }
    }

    private fun extractVersionFromApkName(fileName: String): String? {
        val match = Regex("""v?(\d+(?:\.\d+)+)(?:[-_\s]*(alpha|beta|rc)(?:[-_.\s]*(\d+))?)?""", RegexOption.IGNORE_CASE).find(fileName)
            ?: return null
        val numeric = match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
        val channel = match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }?.uppercase(java.util.Locale.US)
        val channelNum = match.groupValues.getOrNull(3)?.takeIf { it.isNotBlank() }
        return when {
            channel != null && channelNum != null -> "$numeric ($channel $channelNum)"
            channel != null -> "$numeric ($channel)"
            else -> numeric
        }
    }

    private fun normalizeVersionString(raw: String): String {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V")
        val match = Regex("""(\d+(?:\.\d+)*)""").find(trimmed)
        return match?.groupValues?.getOrNull(1) ?: trimmed
    }

    private fun preReleaseRankAndNumber(raw: String): Pair<Int, Int> {
        val lower = raw.lowercase(java.util.Locale.US)
        val match = Regex("""(alpha|pre|preview|beta|rc)(?:[-_.\s]*(\d+))?""").find(lower)
            ?: return 3 to 0 // Stable release ranks above all pre-releases
        val rank = when (match.groupValues[1]) {
            "rc" -> 2
            "beta" -> 1
            else -> 0 // alpha / pre / preview
        }
        val number = match.groupValues.getOrNull(2)?.toIntOrNull() ?: 1
        return rank to number
    }

    private fun sanitizeGitHubUrl(url: String, fallback: String): String {
        val trimmed = url.trim()
        return if (trimmed.startsWith("https://github.com/$GITHUB_OWNER/", ignoreCase = true)) {
            trimmed
        } else {
            fallback
        }
    }

    private fun isTrustedGitHubDownloadUrl(url: String): Boolean = isTrustedGitHubAssetUrl(url)

    fun compareSemanticVersions(candidate: String, current: String): Int {
        val cParts = normalizeVersionString(candidate).split(".").map { it.toIntOrNull() ?: 0 }
        val curParts = normalizeVersionString(current).split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(cParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val a = cParts.getOrElse(i) { 0 }
            val b = curParts.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        val (candRank, candNum) = preReleaseRankAndNumber(candidate)
        val (curRank, curNum) = preReleaseRankAndNumber(current)
        if (candRank != curRank) return candRank.compareTo(curRank)
        return candNum.compareTo(curNum)
    }
}
