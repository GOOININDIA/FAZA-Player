package com.example.browser.engine

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import com.example.MainActivity
import java.util.Locale

enum class FazaBrowserLinkMode(val storageKey: String) {
    USE_FAZA_BROWSER("use_faza_browser"),
    USE_OTHER_BROWSER("use_other_browser");

    companion object {
        fun fromKey(key: String?): FazaBrowserLinkMode =
            entries.firstOrNull { it.storageKey == key } ?: USE_OTHER_BROWSER
    }
}

/**
 * Manages optional FAZA Browser default-browser status, system role picker intents,
 * user preference (Use FAZA Browser vs Use Other Browser), and safe HTTP/HTTPS link routing.
 *
 * Strictly never changes the system default browser without user action, never interferes
 * with Chrome or other installed browsers, and never accepts non-HTTP/HTTPS schemes.
 */
object DefaultBrowserHelper {

    private const val PREFS_NAME = "faza_default_browser_prefs"
    private const val KEY_PREFERRED_MODE = "preferred_browser_mode"
    private const val SAMPLE_HTTPS_URL = "https://www.example.com"

    const val EXTRA_FORCE_FAZA_BROWSER = "com.example.browser.EXTRA_FORCE_FAZA_BROWSER"

    fun getPreferredMode(context: Context): FazaBrowserLinkMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_PREFERRED_MODE, null)
        return if (stored != null) {
            FazaBrowserLinkMode.fromKey(stored)
        } else {
            // Default to respecting the system's existing browser unless FAZA is already default.
            if (isFazaSystemDefaultBrowser(context)) {
                FazaBrowserLinkMode.USE_FAZA_BROWSER
            } else {
                FazaBrowserLinkMode.USE_OTHER_BROWSER
            }
        }
    }

    fun setPreferredMode(context: Context, mode: FazaBrowserLinkMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFERRED_MODE, mode.storageKey)
            .apply()
    }

    fun isFazaSystemDefaultBrowser(context: Context): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_BROWSER)) {
                    return@runCatching roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)
                }
            }
            val resolveInfo = resolveDefaultBrowser(context)
            resolveInfo?.activityInfo?.packageName == context.packageName
        }.getOrDefault(false)
    }

    fun getCurrentSystemDefaultBrowserLabel(context: Context): String {
        return runCatching {
            if (isFazaSystemDefaultBrowser(context)) {
                return@runCatching "FAZA Browser"
            }
            val resolveInfo = resolveDefaultBrowser(context) ?: return@runCatching "Not set"
            val pkg = resolveInfo.activityInfo?.packageName.orEmpty()
            if (pkg.isBlank() || pkg == "android") {
                return@runCatching "Ask every time"
            }
            resolveInfo.loadLabel(context.packageManager)?.toString()?.takeIf { it.isNotBlank() }
                ?: pkg
        }.getOrDefault("Unknown")
    }

    fun isFazaBrowserEnabled(context: Context): Boolean {
        return runCatching {
            val pm = context.packageManager
            val info = pm.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)
            info.enabled && info.applicationInfo.enabled
        }.getOrDefault(false)
    }

    fun createSystemDefaultBrowserIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_BROWSER) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)
            ) {
                return runCatching {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_BROWSER)
                }.getOrNull()
            }
        }
        val manageDefaults = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
        if (manageDefaults.resolveActivity(context.packageManager) != null) {
            return manageDefaults
        }
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }

    fun isSafeIncomingWebUri(uri: Uri?): Boolean {
        if (uri == null) return false
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        if (scheme != "http" && scheme != "https") return false
        return !uri.host.isNullOrBlank()
    }

    /**
     * Opens an HTTP/HTTPS URL following the user's explicit preference:
     * - USE_FAZA_BROWSER (or FAZA is system default): opens inside FAZA Browser activity,
     *   with clean fallback to another installed browser if unavailable.
     * - USE_OTHER_BROWSER: opens via the user's other browser (excluding FAZA so it never loops),
     *   with fallback to the system chooser if needed.
     */
    fun openUrl(context: Context, rawUrl: String) {
        val trimmed = rawUrl.trim()
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
        if (!isSafeIncomingWebUri(parsed)) {
            Toast.makeText(context, "Invalid link address.", Toast.LENGTH_SHORT).show()
            return
        }
        val safeUri = parsed!!
        val preferred = getPreferredMode(context)

        if (preferred == FazaBrowserLinkMode.USE_FAZA_BROWSER && isFazaBrowserEnabled(context)) {
            val openedInsideFaza = launchInsideFazaBrowser(context, safeUri)
            if (openedInsideFaza) return
        }

        val openedExternal = launchInOtherBrowser(context, safeUri)
        if (!openedExternal) {
            Toast.makeText(context, "No browser app found to open this link.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchInsideFazaBrowser(context: Context, uri: Uri): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                component = ComponentName(context, MainActivity::class.java)
                addCategory(Intent.CATEGORY_BROWSABLE)
                putExtra(EXTRA_FORCE_FAZA_BROWSER, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun launchInOtherBrowser(context: Context, uri: Uri): Boolean {
        val pm = context.packageManager
        val baseViewIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }

        val defaultInfo = resolveDefaultBrowser(context, uri)
        val defaultPkg = defaultInfo?.activityInfo?.packageName
        if (!defaultPkg.isNullOrBlank() && defaultPkg != context.packageName && defaultPkg != "android") {
            val direct = Intent(baseViewIntent).apply {
                setPackage(defaultPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching {
                context.startActivity(direct)
                true
            }.getOrDefault(false)
            if (started) return true
        }

        val candidates = queryBrowsers(pm, baseViewIntent)
            .filter { it.activityInfo?.packageName != context.packageName }

        if (candidates.isNotEmpty()) {
            val firstPkg = candidates.first().activityInfo.packageName
            val targetIntent = Intent(baseViewIntent).apply {
                if (candidates.size == 1) {
                    setPackage(firstPkg)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = if (candidates.size > 1) {
                Intent.createChooser(targetIntent, "Open link with").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                targetIntent
            }
            return try {
                context.startActivity(chooser)
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }

        // Final fallback: let Android try any handler (including FAZA if it's the only browser).
        return runCatching {
            val fallback = Intent(baseViewIntent).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            true
        }.getOrDefault(false)
    }

    private fun resolveDefaultBrowser(context: Context, uri: Uri = Uri.parse(SAMPLE_HTTPS_URL)): ResolveInfo? {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        val pm = context.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
    }

    private fun queryBrowsers(pm: PackageManager, intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }
    }
}
