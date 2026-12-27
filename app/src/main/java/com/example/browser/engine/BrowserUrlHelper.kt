package com.example.browser.engine

import android.net.Uri
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import com.example.browser.model.SearchEngine
import java.util.Locale

object BrowserUrlHelper {

    private val blockedSchemes = setOf("javascript", "file", "content", "data", "vbscript")
    private val externalSchemes = setOf("tel", "mailto", "sms", "geo", "intent", "market")
    private val unsafeFileExtensions = setOf(
        "apk", "apks", "xapk", "exe", "msi", "bat", "cmd", "sh", "vbs", "js", "jar", "scr", "com", "pif"
    )
    private val hostRegex = Regex(
        "^(localhost|([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,63}|(\\d{1,3}\\.){3}\\d{1,3})(:\\d{1,5})?([/?#].*)?$"
    )

    fun resolveInputToUrl(
        rawInput: String,
        searchEngine: SearchEngine,
        httpsFirstEnabled: Boolean = true
    ): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""

        val lower = trimmed.lowercase(Locale.US)
        if (blockedSchemes.any { lower.startsWith("$it:") }) {
            return formatSearchUrl(trimmed, searchEngine)
        }

        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            val uri = Uri.parse(trimmed)
            if (httpsFirstEnabled && lower.startsWith("http://") && !isLocalHost(uri.host)) {
                return "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
            }
            return trimmed
        }

        if (!trimmed.contains(' ') && hostRegex.matches(trimmed)) {
            val defaultScheme = if (httpsFirstEnabled && !isLocalHost(trimmed.substringBefore(':'))) {
                "https://"
            } else {
                "http://"
            }
            return "$defaultScheme$trimmed"
        }

        return formatSearchUrl(trimmed, searchEngine)
    }

    fun formatSearchUrl(query: String, searchEngine: SearchEngine): String {
        val encoded = Uri.encode(query.trim())
        return searchEngine.searchUrlTemplate.replace("%s", encoded)
    }

    fun isSafeWebViewUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        return scheme == "http" || scheme == "https"
    }

    fun isExternalAppUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        return scheme in externalSchemes
    }

    fun isBlockedNavigationUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return true
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return true
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return true
        return scheme in blockedSchemes
    }

    fun isLocalHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase(Locale.US)
        return h == "localhost" ||
            h == "127.0.0.1" ||
            h.startsWith("192.168.") ||
            h.startsWith("10.")
    }

    fun displayHostOrTitle(url: String?, title: String?): String {
        val cleanTitle = title?.trim().orEmpty()
        if (cleanTitle.isNotEmpty() && cleanTitle != url) return cleanTitle
        val host = runCatching { Uri.parse(url).host }.getOrNull()
        return host?.removePrefix("www.")?.takeIf { it.isNotBlank() } ?: (url ?: "FAZA Browser")
    }

    fun guessDownloadFileName(
        url: String,
        contentDisposition: String?,
        mimeType: String?
    ): String {
        val headerName = extractContentDispositionFileName(contentDisposition)
        val guessed = headerName ?: runCatching {
            URLUtil.guessFileName(url, contentDisposition, mimeType)
        }.getOrNull()
        val raw = guessed?.takeIf { it.isNotBlank() && it != "downloadfile.bin" }
            ?: run {
                val pathSegment = runCatching { Uri.parse(url).lastPathSegment }.getOrNull()
                if (!pathSegment.isNullOrBlank()) pathSegment else "faza_download_${System.currentTimeMillis()}"
            }
        return sanitizeFileName(raw, mimeType)
    }

    fun sanitizeFileName(rawName: String, mimeType: String? = null): String {
        var cleaned = rawName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace("..", "")
            .replace(Regex("[^a-zA-Z0-9._() -]"), "_")
            .trim()
        if (cleaned.isEmpty() || cleaned == "." || cleaned == "..") {
            cleaned = "faza_download_${System.currentTimeMillis()}"
        }
        if (!cleaned.contains('.') && !mimeType.isNullOrBlank()) {
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            if (!ext.isNullOrBlank()) {
                cleaned = "$cleaned.$ext"
            }
        }
        return if (cleaned.length > 120) {
            val ext = cleaned.substringAfterLast('.', "")
            val stem = cleaned.substringBeforeLast('.', cleaned).take(100)
            if (ext.isNotEmpty()) "$stem.$ext" else stem
        } else {
            cleaned
        }
    }

    fun deduplicateFileName(desiredName: String, existingNames: Set<String>): String {
        val normalizedExisting = existingNames.map { it.lowercase(Locale.US) }.toSet()
        if (desiredName.lowercase(Locale.US) !in normalizedExisting) return desiredName

        val dotIndex = desiredName.lastIndexOf('.')
        val stem = if (dotIndex > 0) desiredName.substring(0, dotIndex) else desiredName
        val ext = if (dotIndex > 0) desiredName.substring(dotIndex) else ""

        var counter = 1
        while (counter < 10_000) {
            val candidate = "$stem ($counter)$ext"
            if (candidate.lowercase(Locale.US) !in normalizedExisting) {
                return candidate
            }
            counter++
        }
        return "${stem}_${System.currentTimeMillis()}$ext"
    }

    fun classifyDownloadSafety(fileName: String, mimeType: String?): Pair<Boolean, Boolean> {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        val mimeLower = mimeType?.lowercase(Locale.US).orEmpty()
        val isApk = ext == "apk" || ext == "apks" || ext == "xapk" ||
            mimeLower == "application/vnd.android.package-archive"
        val isUnsafe = isApk || ext in unsafeFileExtensions
        return isUnsafe to isApk
    }

    fun resolveMimeType(fileName: String, declaredMimeType: String?): String {
        val cleaned = declaredMimeType?.substringBefore(';')?.trim().orEmpty()
        if (cleaned.isNotEmpty() && cleaned != "application/octet-stream") return cleaned
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        var value = bytes.toDouble()
        var unitIdx = 0
        while (value >= 1024.0 && unitIdx < units.lastIndex) {
            value /= 1024.0
            unitIdx++
        }
        return if (unitIdx == 0) {
            "${bytes} B"
        } else {
            String.format(Locale.US, "%.1f %s", value, units[unitIdx])
        }
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 KB/s"
        val kbps = bytesPerSec / 1024.0
        return if (kbps >= 1024.0) {
            String.format(Locale.US, "%.1f MB/s", kbps / 1024.0)
        } else {
            String.format(Locale.US, "%.0f KB/s", kbps.coerceAtLeast(1.0))
        }
    }

    fun formatEta(
        etaSeconds: Long,
        totalBytes: Long,
        hasSpeedSample: Boolean
    ): String {
        if (totalBytes <= 0L) return "Unknown"
        if (!hasSpeedSample || etaSeconds < 0L) return "Calculating..."
        val clamped = etaSeconds.coerceAtLeast(0L)
        val hours = clamped / 3600L
        val minutes = (clamped % 3600L) / 60L
        val seconds = clamped % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationWords(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(1L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val parts = mutableListOf<String>()
        if (hours > 0L) parts += if (hours == 1L) "1 hour" else "$hours hours"
        if (minutes > 0L) parts += if (minutes == 1L) "1 minute" else "$minutes minutes"
        if (seconds > 0L && hours == 0L) parts += if (seconds == 1L) "1 second" else "$seconds seconds"
        return parts.joinToString(" ").ifEmpty { "1 second" }
    }

    fun extractContentDispositionFileName(contentDisposition: String?): String? {
        if (contentDisposition.isNullOrBlank()) return null
        val utf8Match = Regex("filename\\*\\s*=\\s*(?:UTF-8''|utf-8'')([^;\\r\\n]+)")
            .find(contentDisposition)
            ?.groupValues?.getOrNull(1)
            ?.trim('"', ' ')
        if (!utf8Match.isNullOrBlank()) {
            return runCatching { java.net.URLDecoder.decode(utf8Match, "UTF-8") }.getOrNull()
        }
        val plainMatch = Regex("filename\\s*=\\s*\"?([^\";\\r\\n]+)\"?", RegexOption.IGNORE_CASE)
            .find(contentDisposition)
            ?.groupValues?.getOrNull(1)
            ?.trim()
        return plainMatch?.takeIf { it.isNotBlank() }
    }
}
