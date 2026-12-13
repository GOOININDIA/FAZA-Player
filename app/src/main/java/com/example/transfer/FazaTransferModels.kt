package com.example.transfer

import java.net.Inet4Address
import java.net.NetworkInterface

enum class TransferCategory(val label: String) {
    VIDEO("Video"),
    PHOTO("Photo"),
    APP("App"),
    AUDIO("Audio"),
    FILE("File")
}

enum class TransferDirection {
    SEND,
    RECEIVE
}

enum class TransferStatus {
    QUEUED,
    TRANSFERRING,
    COMPLETED,
    FAILED
}

data class TransferQueueItem(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
    val category: TransferCategory,
    val uriString: String? = null,
    val filePath: String? = null,
    val packageName: String? = null
)

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val versionName: String,
    val apkPath: String,
    val apkSizeBytes: Long
)

data class DiscoveredTransferPeer(
    val deviceName: String,
    val host: String,
    val port: Int,
    val pin: String,
    val fileCount: Int,
    val totalBytes: Long,
    val lastSeenMs: Long
) {
    val endpointKey: String get() = "$host:$port"
}

data class TransferProgressItem(
    val id: String,
    val fileName: String,
    val category: TransferCategory,
    val bytesTransferred: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val direction: TransferDirection,
    val status: TransferStatus,
    val savedLocationLabel: String? = null,
    val errorMessage: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = when {
            status == TransferStatus.COMPLETED -> 1f
            totalBytes > 0L -> (bytesTransferred.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

data class TransferServerState(
    val isRunning: Boolean = false,
    val hostIp: String = "",
    val port: Int = 8787,
    val pin: String = "",
    val deviceName: String = "",
    val activeConnections: Int = 0,
    val totalBytesServed: Long = 0L,
    val currentSpeedBytesPerSec: Long = 0L,
    val errorMessage: String? = null
) {
    val shareUrl: String
        get() = if (isRunning && hostIp.isNotBlank()) "http://$hostIp:$port" else ""

    val quickPinUrl: String
        get() = if (isRunning && hostIp.isNotBlank()) "http://$hostIp:$port/?pin=$pin" else ""
}

object TransferNetworkUtils {
    const val DEFAULT_PORT = 8787
    const val DISCOVERY_UDP_PORT = 45787
    const val NSD_SERVICE_TYPE = "_fazatransfer._tcp."
    const val STREAM_BUFFER_SIZE = 262_144 // 256 KB chunks for high-throughput LAN transfers
    const val SOCKET_BUFFER_SIZE = 524_288 // 512 KB TCP send/receive window

    /**
     * Finds the best active local Wi-Fi or Mobile Hotspot IPv4 address for offline LAN transfer.
     */
    fun resolveLocalLanIp(): String {
        val candidates = mutableListOf<Pair<Int, String>>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val ifaceName = iface.name.lowercase()
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (!isPrivateLanIp(ip)) continue
                        val priority = when {
                            ifaceName.startsWith("wlan") -> 100
                            ifaceName.startsWith("ap") || ifaceName.startsWith("swlan") || ifaceName.contains("softap") -> 95
                            ifaceName.startsWith("eth") -> 85
                            ifaceName.startsWith("rndis") || ifaceName.startsWith("usb") -> 75
                            ip.startsWith("192.168.") -> 70
                            ip.startsWith("10.") -> 60
                            else -> 50
                        }
                        candidates.add(priority to ip)
                    }
                }
            }
        }
        return candidates.maxByOrNull { it.first }?.second ?: "127.0.0.1"
    }

    /**
     * Restricts client connections strictly to private offline LAN / Hotspot / loopback IPv4 ranges.
     */
    fun isPrivateLanIp(host: String): Boolean {
        val clean = host.trim()
        val parts = clean.split(".")
        if (parts.size != 4) return false
        val nums = parts.map { it.toIntOrNull() ?: return false }
        if (nums.any { it !in 0..255 }) return false
        val (a, b, _, _) = nums
        return a == 10 ||
            (a == 192 && b == 168) ||
            (a == 172 && b in 16..31) ||
            (a == 169 && b == 254) ||
            (a == 127 && b == 0)
    }

    fun sanitizeFileName(rawName: String, fallback: String = "transfer_file"): String {
        val base = rawName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace("..", "_")
            .replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]"), "_")
            .trim()
            .trimStart('.')
        return base.ifBlank { fallback }.take(180)
    }

    fun inferCategory(fileName: String, mimeType: String): TransferCategory {
        val lowerMime = mimeType.lowercase()
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when {
            lowerMime.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "webm", "avi", "m4v", "3gp", "ts") ->
                TransferCategory.VIDEO
            lowerMime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp") ->
                TransferCategory.PHOTO
            lowerMime == "application/vnd.android.package-archive" || ext in setOf("apk", "apks", "xapk") ->
                TransferCategory.APP
            lowerMime.startsWith("audio/") || ext in setOf("mp3", "m4a", "wav", "flac", "ogg", "aac", "opus") ->
                TransferCategory.AUDIO
            else -> TransferCategory.FILE
        }
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 MB/s"
        val kb = bytesPerSec / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 100.0 -> String.format(java.util.Locale.US, "%.0f MB/s", mb)
            mb >= 1.0 -> String.format(java.util.Locale.US, "%.1f MB/s", mb)
            kb >= 1.0 -> String.format(java.util.Locale.US, "%.0f KB/s", kb)
            else -> "$bytesPerSec B/s"
        }
    }
}
