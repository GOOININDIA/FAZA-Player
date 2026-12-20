package com.example.vault

import android.content.IntentSender
import android.net.Uri
import androidx.compose.runtime.Immutable

enum class VaultFileCategory(val label: String) {
    VIDEO("Videos"),
    AUDIO("Audio"),
    IMAGE("Images"),
    OTHER("Files")
}

enum class VaultSortOption(val label: String) {
    NEWEST("Newest First"),
    NAME_ASC("Name (A–Z)"),
    SIZE_DESC("Largest First"),
    TYPE("File Type")
}

enum class VaultViewMode {
    GRID,
    LIST
}

enum class VaultLockState {
    LOADING,
    NEEDS_SETUP,
    LOCKED,
    UNLOCKED
}

@Immutable
data class VaultItem(
    val id: String,
    val displayName: String,
    val extension: String,
    val mimeType: String,
    val category: VaultFileCategory,
    val sizeBytes: Long,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val addedAtMs: Long = System.currentTimeMillis(),
    val sha256: String = "",
    val hasThumbnail: Boolean = false,
    val originalRelativePath: String = ""
) {
    val formatLabel: String
        get() = extension.takeIf { it.isNotBlank() }?.uppercase()
            ?: mimeType.substringAfter('/', "").uppercase().takeIf { it.isNotBlank() }
            ?: category.label.uppercase()
}

data class PendingOriginalRemoval(
    val vaultItemId: String,
    val displayName: String,
    val sourceUri: Uri,
    val mediaStoreUri: Uri?,
    val intentSender: IntentSender?,
    val isApi29Recoverable: Boolean = false
)

data class VaultTransferProgress(
    val title: String,
    val currentIndex: Int,
    val totalCount: Int
)

data class VaultUiState(
    val lockState: VaultLockState = VaultLockState.LOADING,
    val items: List<VaultItem> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: VaultFileCategory? = null,
    val sortOption: VaultSortOption = VaultSortOption.NEWEST,
    val viewMode: VaultViewMode = VaultViewMode.GRID,
    val failedAttempts: Int = 0,
    val lockoutRemainingSeconds: Int = 0,
    val requirePasscodeAfterLockout: Boolean = false,
    val pinErrorMessage: String? = null,
    val newlyGeneratedRecoveryCode: String? = null,
    val transferProgress: VaultTransferProgress? = null,
    val pendingOriginalRemovals: List<PendingOriginalRemoval> = emptyList(),
    val unremovableOriginalItems: List<PendingOriginalRemoval> = emptyList(),
    val statusMessage: String? = null,
    val biometricAvailability: VaultBiometricAvailability = VaultBiometricAvailability.UNAVAILABLE,
    val biometricEnabled: Boolean = true,
    val biometricLabel: String = "Fingerprint or Face",
    val isAuthBusy: Boolean = false
)

fun formatVaultLockoutDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return when {
        hours > 0 -> String.format(java.util.Locale.US, "%dh %02dm %02ds", hours, minutes, seconds)
        minutes > 0 -> String.format(java.util.Locale.US, "%dm %02ds", minutes, seconds)
        else -> "${seconds}s"
    }
}
