package com.example.transfer

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class QuickShareAvailability(
    val isDirectQuickShareAvailable: Boolean = false,
    val targetPackage: String? = null,
    val targetClassName: String? = null,
    val providerLabel: String = "Google Quick Share"
)

data class QuickShareLaunchResult(
    val launched: Boolean,
    val usedDirectQuickShare: Boolean,
    val itemCount: Int,
    val message: String
)

/**
 * Integrates FAZA TRANSFER with Google Quick Share (formerly Nearby Share) via secure
 * AndroidX FileProvider content URIs, ClipData URI read grants, and direct GMS Quick Share
 * activity resolution with graceful fallback to the system Android Sharesheet.
 */
object GoogleQuickShareManager {

    private const val STAGING_DIR_NAME = "quickshare_staging"
    private const val STAGING_TTL_MS = 6L * 60L * 60L * 1000L

    private val QUICK_SHARE_PACKAGES = listOf(
        "com.google.android.gms",
        "com.samsung.android.app.sharelive"
    )

    private val KNOWN_SEND_COMPONENTS = listOf(
        ComponentName("com.google.android.gms", "com.google.android.gms.nearby.sharing.ShareSheetActivity"),
        ComponentName("com.google.android.gms", "com.google.android.gms.nearby.sharing.SendSurfaceActivity"),
        ComponentName("com.google.android.gms", "com.google.android.gms.nearby.sharing.NearbySharingActivity"),
        ComponentName("com.samsung.android.app.sharelive", "com.samsung.android.app.sharelive.presentation.main.MainActivity")
    )

    private val RECEIVE_INTENTS = listOf(
        Intent("com.google.android.gms.nearby.sharing.RECEIVE"),
        Intent().setComponent(
            ComponentName(
                "com.google.android.gms",
                "com.google.android.gms.nearby.sharing.ReceiveSurfaceActivity"
            )
        ),
        Intent("com.google.android.gms.settings.NEARBY_SHARING_SETTINGS"),
        Intent().setComponent(
            ComponentName(
                "com.google.android.gms",
                "com.google.android.gms.nearby.sharing.SettingsActivity"
            )
        )
    )

    fun detectAvailability(context: Context): QuickShareAvailability {
        val probeSingle = Intent(Intent.ACTION_SEND).apply { type = "*/*" }
        val resolved = findQuickShareSendComponent(context, probeSingle)
        return if (resolved != null) {
            val label = if (resolved.packageName == "com.samsung.android.app.sharelive") {
                "Quick Share"
            } else {
                "Google Quick Share"
            }
            QuickShareAvailability(
                isDirectQuickShareAvailable = true,
                targetPackage = resolved.packageName,
                targetClassName = resolved.className,
                providerLabel = label
            )
        } else {
            QuickShareAvailability(
                isDirectQuickShareAvailable = false,
                targetPackage = null,
                targetClassName = null,
                providerLabel = "Google Quick Share"
            )
        }
    }

    /**
     * Stages local file paths (such as installed app APKs) into our FileProvider cache directory
     * and validates content:// URIs so Google Quick Share receives readable, grantable URIs.
     */
    suspend fun prepareShareableUris(
        context: Context,
        items: List<TransferQueueItem>
    ): List<Pair<TransferQueueItem, Uri>> = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, STAGING_DIR_NAME).apply { mkdirs() }
        pruneExpiredStagingFiles(stagingDir)

        val authority = "${context.packageName}.fileprovider"
        val results = mutableListOf<Pair<TransferQueueItem, Uri>>()

        items.forEach { item ->
            val resolvedUri = resolveOrStageItemUri(context, stagingDir, authority, item)
            if (resolvedUri != null) {
                results.add(item to resolvedUri)
            }
        }
        results
    }

    /**
     * Launches Google Quick Share directly for the provided prepared URIs.
     * Falls back cleanly to the Android Sharesheet if Quick Share is unavailable on the device.
     */
    fun launchQuickShareSend(
        context: Context,
        preparedItems: List<Pair<TransferQueueItem, Uri>>
    ): QuickShareLaunchResult {
        if (preparedItems.isEmpty()) {
            return QuickShareLaunchResult(
                launched = false,
                usedDirectQuickShare = false,
                itemCount = 0,
                message = "No readable files available to share"
            )
        }

        val uris = preparedItems.map { it.second }
        val mimeType = computeSharedMimeType(preparedItems.map { it.first })
        val isMultiple = uris.size > 1

        val baseIntent = Intent(
            if (isMultiple) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND
        ).apply {
            type = mimeType
            if (isMultiple) {
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            } else {
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
            putExtra(
                Intent.EXTRA_TITLE,
                if (isMultiple) "${uris.size} files from FAZA TRANSFER" else preparedItems.first().first.name
            )
            clipData = buildClipData(uris, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val quickShareComponent = findQuickShareSendComponent(context, baseIntent)
        if (quickShareComponent != null) {
            val directIntent = Intent(baseIntent).apply {
                component = quickShareComponent
                setPackage(quickShareComponent.packageName)
            }
            grantReadPermissions(context, quickShareComponent.packageName, uris)

            val launchedDirectly = runCatching {
                context.startActivity(directIntent)
            }.isSuccess

            if (launchedDirectly) {
                return QuickShareLaunchResult(
                    launched = true,
                    usedDirectQuickShare = true,
                    itemCount = uris.size,
                    message = "Opening Google Quick Share for ${uris.size} file(s)"
                )
            }
        }

        // Seamless fallback to system Android Sharesheet (where Quick Share is pinned at top on Android 12+)
        val chooserIntent = Intent.createChooser(baseIntent, "Send via Google Quick Share").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val chooserLaunched = runCatching {
            context.startActivity(chooserIntent)
        }.isSuccess

        return if (chooserLaunched) {
            QuickShareLaunchResult(
                launched = true,
                usedDirectQuickShare = false,
                itemCount = uris.size,
                message = "Select Google Quick Share to send ${uris.size} file(s)"
            )
        } else {
            QuickShareLaunchResult(
                launched = false,
                usedDirectQuickShare = false,
                itemCount = 0,
                message = "Unable to open Google Quick Share on this device"
            )
        }
    }

    /**
     * Opens the native Google Quick Share Receive / Device Visibility screen so nearby devices
     * can immediately discover and send files to this device.
     */
    fun launchQuickShareReceive(context: Context): Boolean {
        for (template in RECEIVE_INTENTS) {
            val candidate = Intent(template).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (canResolveActivity(context, candidate)) {
                val started = runCatching { context.startActivity(candidate) }.isSuccess
                if (started) return true
            }
        }
        return openQuickShareSettings(context)
    }

    /**
     * Opens Google Quick Share visibility & device name settings, falling back to Android
     * Connected Devices / Bluetooth settings if Quick Share settings aren't exposed directly.
     */
    fun openQuickShareSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent("com.google.android.gms.settings.NEARBY_SHARING_SETTINGS"),
            Intent().setComponent(
                ComponentName(
                    "com.google.android.gms",
                    "com.google.android.gms.nearby.sharing.SettingsActivity"
                )
            ),
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (template in candidates) {
            val intent = Intent(template).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (canResolveActivity(context, intent)) {
                if (runCatching { context.startActivity(intent) }.isSuccess) return true
            }
        }
        return false
    }

    private fun resolveOrStageItemUri(
        context: Context,
        stagingDir: File,
        authority: String,
        item: TransferQueueItem
    ): Uri? {
        // 1. Local file path (e.g. Installed App APK from /data/app/.../base.apk) -> stage into FileProvider cache
        val rawPath = item.filePath
        if (!rawPath.isNullOrBlank()) {
            val sourceFile = File(rawPath)
            if (sourceFile.exists() && sourceFile.canRead()) {
                val safeName = TransferNetworkUtils.sanitizeFileName(item.name, "faza_shared_file")
                val stagedFile = File(stagingDir, "${item.id.take(8)}_$safeName")
                val needsCopy = !stagedFile.exists() || stagedFile.length() != sourceFile.length()
                if (needsCopy) {
                    runCatching {
                        FileInputStream(sourceFile).use { input ->
                            FileOutputStream(stagedFile).use { output ->
                                input.copyTo(output, bufferSize = 131_072)
                            }
                        }
                    }.onFailure { return null }
                }
                return runCatching {
                    FileProvider.getUriForFile(context, authority, stagedFile)
                }.getOrNull()
            }
        }

        // 2. Content URI (MediaStore / SAF DocumentFile / Photo Picker)
        val rawUriStr = item.uriString ?: return null
        val parsedUri = runCatching { Uri.parse(rawUriStr) }.getOrNull() ?: return null

        if (parsedUri.scheme.equals("content", ignoreCase = true)) {
            // MediaStore URIs work natively with Quick Share; verify readability first
            val isReadable = runCatching {
                context.contentResolver.openAssetFileDescriptor(parsedUri, "r")?.use { true } ?: false
            }.getOrDefault(false)
            if (isReadable) {
                return parsedUri
            }
        }

        if (parsedUri.scheme.equals("file", ignoreCase = true)) {
            val filePath = parsedUri.path ?: return null
            val sourceFile = File(filePath)
            if (sourceFile.exists() && sourceFile.canRead()) {
                val safeName = TransferNetworkUtils.sanitizeFileName(item.name, sourceFile.name)
                val stagedFile = File(stagingDir, "${item.id.take(8)}_$safeName")
                if (!stagedFile.exists() || stagedFile.length() != sourceFile.length()) {
                    runCatching {
                        FileInputStream(sourceFile).use { input ->
                            FileOutputStream(stagedFile).use { output ->
                                input.copyTo(output, bufferSize = 131_072)
                            }
                        }
                    }.onFailure { return null }
                }
                return runCatching {
                    FileProvider.getUriForFile(context, authority, stagedFile)
                }.getOrNull()
            }
        }

        return null
    }

    private fun findQuickShareSendComponent(context: Context, sendIntent: Intent): ComponentName? {
        val pm = context.packageManager

        // 1. Query matching share targets dynamically for Google Play Services / Quick Share
        val resolvedList = queryActivitiesCompat(pm, sendIntent)
        val dynamicMatch = resolvedList.firstOrNull { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@firstOrNull false
            val cls = ri.activityInfo?.name.orEmpty().lowercase()
            val label = runCatching { ri.loadLabel(pm)?.toString().orEmpty().lowercase() }.getOrDefault("")
            (pkg == "com.google.android.gms" && (cls.contains("nearby.sharing") || cls.contains("quickshare") || label.contains("quick share") || label.contains("nearby"))) ||
                pkg == "com.samsung.android.app.sharelive"
        }
        if (dynamicMatch?.activityInfo != null) {
            return ComponentName(dynamicMatch.activityInfo.packageName, dynamicMatch.activityInfo.name)
        }

        // 2. Fallback check against well-known Quick Share component names
        for (component in KNOWN_SEND_COMPONENTS) {
            val explicit = Intent(sendIntent).apply { this.component = component }
            if (canResolveActivity(context, explicit)) {
                return component
            }
        }

        // 3. Check if any GMS activity responds directly under package filter
        for (pkg in QUICK_SHARE_PACKAGES) {
            val pkgIntent = Intent(sendIntent).apply { setPackage(pkg) }
            val matches = queryActivitiesCompat(pm, pkgIntent)
            val first = matches.firstOrNull()?.activityInfo
            if (first != null) {
                return ComponentName(first.packageName, first.name)
            }
        }

        return null
    }

    private fun queryActivitiesCompat(pm: PackageManager, intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }

    private fun canResolveActivity(context: Context, intent: Intent): Boolean {
        val pm = context.packageManager
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved != null
    }

    private fun grantReadPermissions(context: Context, targetPackage: String, uris: List<Uri>) {
        uris.forEach { uri ->
            runCatching {
                context.grantUriPermission(
                    targetPackage,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    private fun buildClipData(uris: List<Uri>, mimeType: String): ClipData {
        val first = uris.first()
        val clip = ClipData("FAZA TRANSFER", arrayOf(mimeType), ClipData.Item(first))
        for (i in 1 until uris.size) {
            clip.addItem(ClipData.Item(uris[i]))
        }
        return clip
    }

    private fun computeSharedMimeType(items: List<TransferQueueItem>): String {
        if (items.isEmpty()) return "*/*"
        if (items.size == 1) {
            return items.first().mimeType.ifBlank { "*/*" }
        }
        val categories = items.map { it.category }.toSet()
        return if (categories.size == 1) {
            when (categories.first()) {
                TransferCategory.VIDEO -> "video/*"
                TransferCategory.PHOTO -> "image/*"
                TransferCategory.AUDIO -> "audio/*"
                TransferCategory.APP -> "application/vnd.android.package-archive"
                TransferCategory.FILE -> "*/*"
            }
        } else {
            "*/*"
        }
    }

    private fun pruneExpiredStagingFiles(stagingDir: File) {
        val cutoff = System.currentTimeMillis() - STAGING_TTL_MS
        runCatching {
            stagingDir.listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < cutoff) {
                    file.delete()
                }
            }
        }
    }
}
