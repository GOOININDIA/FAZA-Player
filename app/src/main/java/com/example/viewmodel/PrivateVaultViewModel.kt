package com.example.viewmodel

import android.app.Application
import android.content.IntentSender
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.vault.PendingOriginalRemoval
import com.example.vault.PinVerificationResult
import com.example.vault.VaultBiometricAvailability
import com.example.vault.VaultBiometricHelper
import com.example.vault.VaultFileCategory
import com.example.vault.VaultImportOutcome
import com.example.vault.VaultItem
import com.example.vault.VaultLockState
import com.example.vault.VaultRepository
import com.example.vault.VaultSortOption
import com.example.vault.VaultTransferProgress
import com.example.vault.VaultUiState
import com.example.vault.VaultViewMode
import com.example.vault.formatVaultLockoutDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PrivateVaultViewModel(application: Application) : AndroidViewModel(application) {

    val repository: VaultRepository = VaultRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        VaultUiState(
            lockState = runCatching {
                if (repository.securityManager.isPinConfigured()) {
                    VaultLockState.LOCKED
                } else {
                    VaultLockState.NEEDS_SETUP
                }
            }.getOrDefault(VaultLockState.NEEDS_SETUP)
        )
    )
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private var lockoutTickerJob: Job? = null

    // Strictly in-memory thumbnail cache — wiped completely when vault locks
    private val thumbnailCache = object : LruCache<String, Bitmap>(48) {
        override fun entryRemoved(evicted: Boolean, key: String?, oldValue: Bitmap?, newValue: Bitmap?) {
            // Compose ImageBitmap holds references briefly; do not force-recycle while composing
        }
    }

    init {
        refreshLockStatus()
    }

    fun refreshLockStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.cleanupIncompleteAndTempFiles()
                val appCtx = getApplication<Application>().applicationContext
                val configured = repository.securityManager.isPinConfigured()
                val lockoutSec = repository.securityManager.getLockoutRemainingSeconds()
                val failed = repository.securityManager.getFailedAttempts()
                val requirePasscode = repository.securityManager.isPasscodeRequiredAfterLockout()
                val bioAvailability = VaultBiometricHelper.checkAvailability(appCtx)
                val bioLabel = VaultBiometricHelper.getModalityLabel(appCtx)
                val bioEnabled = if (configured) repository.securityManager.isBiometricEnabled() else true
                _uiState.update { state ->
                    val nextLock = if (!configured) {
                        VaultLockState.NEEDS_SETUP
                    } else if (state.lockState == VaultLockState.UNLOCKED) {
                        VaultLockState.UNLOCKED
                    } else {
                        VaultLockState.LOCKED
                    }
                    state.copy(
                        lockState = nextLock,
                        failedAttempts = failed,
                        lockoutRemainingSeconds = lockoutSec,
                        requirePasscodeAfterLockout = requirePasscode,
                        pinErrorMessage = if (lockoutSec > 0) {
                            buildLockoutMessage(lockoutSec, requirePasscode)
                        } else {
                            null
                        },
                        biometricAvailability = bioAvailability,
                        biometricEnabled = bioEnabled,
                        biometricLabel = bioLabel
                    )
                }
                if (lockoutSec > 0) {
                    startLockoutCountdown(lockoutSec)
                }
            } catch (_: Throwable) {
                _uiState.update { state ->
                    if (state.lockState == VaultLockState.LOADING) {
                        state.copy(lockState = VaultLockState.NEEDS_SETUP)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun createPin(pin: String) {
        if (_uiState.value.isAuthBusy) return
        _uiState.update { it.copy(isAuthBusy = true, pinErrorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val appCtx = getApplication<Application>().applicationContext
                val recoveryCode = repository.securityManager.setupPin(pin)
                val items = repository.loadItems()
                val bioAvailability = VaultBiometricHelper.checkAvailability(appCtx)
                val bioLabel = VaultBiometricHelper.getModalityLabel(appCtx)
                val bioEnabled = repository.securityManager.isBiometricEnabled()
                _uiState.update {
                    it.copy(
                        lockState = VaultLockState.UNLOCKED,
                        items = items,
                        failedAttempts = 0,
                        lockoutRemainingSeconds = 0,
                        pinErrorMessage = null,
                        newlyGeneratedRecoveryCode = recoveryCode,
                        biometricAvailability = bioAvailability,
                        biometricEnabled = bioEnabled,
                        biometricLabel = bioLabel,
                        isAuthBusy = false
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        pinErrorMessage = "Could not set up PIN. Please try again.",
                        isAuthBusy = false
                    )
                }
            }
        }
    }

    fun unlockWithPin(pin: String) {
        if (_uiState.value.isAuthBusy) return
        _uiState.update { it.copy(isAuthBusy = true, pinErrorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            when (val result = repository.securityManager.verifyPin(pin)) {
                is PinVerificationResult.Success -> {
                    lockoutTickerJob?.cancel()
                    val items = repository.loadItems()
                    _uiState.update {
                        it.copy(
                            lockState = VaultLockState.UNLOCKED,
                            items = items,
                            failedAttempts = 0,
                            lockoutRemainingSeconds = 0,
                            requirePasscodeAfterLockout = false,
                            pinErrorMessage = null,
                            isAuthBusy = false
                        )
                    }
                }

                is PinVerificationResult.InvalidPin -> {
                    val isDayLock = repository.securityManager.isPasscodeRequiredAfterLockout()
                    _uiState.update {
                        it.copy(
                            failedAttempts = result.failedAttempts,
                            lockoutRemainingSeconds = result.lockoutRemainingSeconds,
                            requirePasscodeAfterLockout = isDayLock,
                            isAuthBusy = false,
                            pinErrorMessage = if (result.lockoutRemainingSeconds > 0) {
                                buildLockoutMessage(result.lockoutRemainingSeconds, isDayLock)
                            } else {
                                "Incorrect PIN. Please try again."
                            }
                        )
                    }
                    if (result.lockoutRemainingSeconds > 0) {
                        startLockoutCountdown(result.lockoutRemainingSeconds)
                    }
                }

                is PinVerificationResult.LockedOut -> {
                    val isDayLock = repository.securityManager.isPasscodeRequiredAfterLockout()
                    _uiState.update {
                        it.copy(
                            lockoutRemainingSeconds = result.lockoutRemainingSeconds,
                            requirePasscodeAfterLockout = isDayLock,
                            isAuthBusy = false,
                            pinErrorMessage = buildLockoutMessage(result.lockoutRemainingSeconds, isDayLock)
                        )
                    }
                    startLockoutCountdown(result.lockoutRemainingSeconds)
                }

                is PinVerificationResult.NotConfigured -> {
                    _uiState.update {
                        it.copy(
                            lockState = VaultLockState.NEEDS_SETUP,
                            requirePasscodeAfterLockout = false,
                            pinErrorMessage = null,
                            isAuthBusy = false
                        )
                    }
                }
            }
        }
    }

    fun unlockWithBiometric() {
        viewModelScope.launch(Dispatchers.IO) {
            val allowed = repository.securityManager.recordBiometricUnlockSuccess()
            if (allowed) {
                lockoutTickerJob?.cancel()
                val items = repository.loadItems()
                _uiState.update {
                    it.copy(
                        lockState = VaultLockState.UNLOCKED,
                        items = items,
                        failedAttempts = 0,
                        lockoutRemainingSeconds = 0,
                        requirePasscodeAfterLockout = false,
                        pinErrorMessage = null
                    )
                }
            } else {
                val lockoutSec = repository.securityManager.getLockoutRemainingSeconds()
                val requirePasscode = repository.securityManager.isPasscodeRequiredAfterLockout()
                _uiState.update {
                    it.copy(
                        lockoutRemainingSeconds = lockoutSec,
                        requirePasscodeAfterLockout = requirePasscode,
                        pinErrorMessage = when {
                            lockoutSec > 0 -> buildLockoutMessage(lockoutSec, requirePasscode)
                            requirePasscode -> "Use your password or passcode to unlock Private Vault."
                            else -> "Biometric unlock is disabled. Enter your 4-digit PIN."
                        }
                    )
                }
                if (lockoutSec > 0) {
                    startLockoutCountdown(lockoutSec)
                }
            }
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val appCtx = getApplication<Application>().applicationContext
            val availability = VaultBiometricHelper.checkAvailability(appCtx)
            if (enabled && availability != VaultBiometricAvailability.AVAILABLE) {
                _uiState.update {
                    it.copy(
                        biometricAvailability = availability,
                        statusMessage = if (availability == VaultBiometricAvailability.NONE_ENROLLED) {
                            "Set up Fingerprint or Face Unlock in Android Settings first"
                        } else {
                            "Biometric hardware is unavailable on this device"
                        }
                    )
                }
                return@launch
            }
            val saved = repository.securityManager.setBiometricEnabled(enabled)
            if (saved) {
                _uiState.update {
                    it.copy(
                        biometricAvailability = availability,
                        biometricEnabled = enabled,
                        statusMessage = if (enabled) {
                            "${it.biometricLabel} unlock enabled"
                        } else {
                            "Biometric unlock disabled — 4-digit PIN required"
                        }
                    )
                }
            }
        }
    }

    fun reportBiometricError(message: String?) {
        if (!message.isNullOrBlank()) {
            _uiState.update { it.copy(pinErrorMessage = message) }
        }
    }

    fun changePin(currentPin: String, newPin: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { repository.securityManager.changePin(currentPin, newPin) }.getOrDefault(false)
            }
            if (ok) {
                _uiState.update { it.copy(statusMessage = "Vault PIN updated securely") }
                onResult(true, "PIN changed successfully")
            } else {
                onResult(false, "Current PIN is incorrect")
            }
        }
    }

    fun recoverPinWithCode(
        recoveryCode: String,
        newPin: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val rotatedCode = withContext(Dispatchers.IO) {
                runCatching { repository.securityManager.recoverAndResetPin(recoveryCode, newPin) }.getOrNull()
            }
            if (rotatedCode != null) {
                lockoutTickerJob?.cancel()
                _uiState.update {
                    it.copy(
                        lockState = VaultLockState.LOCKED,
                        failedAttempts = 0,
                        lockoutRemainingSeconds = 0,
                        requirePasscodeAfterLockout = false,
                        pinErrorMessage = null,
                        newlyGeneratedRecoveryCode = rotatedCode,
                        statusMessage = "PIN reset complete. Save your new recovery code and unlock."
                    )
                }
                onResult(true, rotatedCode)
            } else {
                onResult(false, "Invalid recovery code")
            }
        }
    }

    fun wipeAndResetVault(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            lockoutTickerJob?.cancel()
            clearSensitiveInMemoryData()
            withContext(Dispatchers.IO) {
                repository.wipeEntireVault()
            }
            _uiState.value = VaultUiState(
                lockState = VaultLockState.NEEDS_SETUP,
                statusMessage = "Vault reset. All previous encrypted files were permanently erased."
            )
            onComplete()
        }
    }

    /**
     * Immediately locks Private Vault and wipes all sensitive decrypted state,
     * in-memory thumbnails, search terms, and temporary session files.
     */
    fun lockVault() {
        val current = _uiState.value.lockState
        clearSensitiveInMemoryData()
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearTemporarySessionFiles()
        }
        val nextLock = if (current == VaultLockState.NEEDS_SETUP) {
            VaultLockState.NEEDS_SETUP
        } else {
            VaultLockState.LOCKED
        }
        _uiState.update {
            it.copy(
                lockState = nextLock,
                items = emptyList(),
                searchQuery = "",
                selectedCategory = null,
                newlyGeneratedRecoveryCode = null,
                pinErrorMessage = null,
                isAuthBusy = false,
                transferProgress = null,
                pendingOriginalRemovals = emptyList(),
                unremovableOriginalItems = emptyList()
            )
        }
    }

    fun dismissRecoveryCode() {
        _uiState.update { it.copy(newlyGeneratedRecoveryCode = null) }
    }

    fun clearPinError() {
        _uiState.update { it.copy(pinErrorMessage = null) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSelectedCategory(category: VaultFileCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setSortOption(option: VaultSortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun toggleViewMode() {
        _uiState.update {
            it.copy(
                viewMode = if (it.viewMode == VaultViewMode.GRID) VaultViewMode.LIST else VaultViewMode.GRID
            )
        }
    }

    fun importUris(uris: List<Uri>, onPublicMediaChanged: () -> Unit) {
        if (uris.isEmpty() || _uiState.value.lockState != VaultLockState.UNLOCKED) return
        viewModelScope.launch {
            val total = uris.size
            var movedCount = 0
            var duplicateCount = 0
            var failedCount = 0
            val needsConsent = mutableListOf<PendingOriginalRemoval>()
            val unremovable = mutableListOf<PendingOriginalRemoval>()

            uris.forEachIndexed { idx, uri ->
                _uiState.update {
                    it.copy(
                        transferProgress = VaultTransferProgress(
                            title = "Encrypting & hiding files…",
                            currentIndex = idx + 1,
                            totalCount = total
                        )
                    )
                }
                when (val outcome = repository.importUriToVault(uri)) {
                    is VaultImportOutcome.MovedCleanly -> movedCount++
                    is VaultImportOutcome.DuplicateSkipped -> {
                        duplicateCount++
                        outcome.removal?.let { rem ->
                            if (rem.intentSender != null) needsConsent.add(rem)
                        }
                    }
                    is VaultImportOutcome.NeedsDeleteConsent -> needsConsent.add(outcome.pendingRemoval)
                    is VaultImportOutcome.OriginalCouldNotBeDeleted -> unremovable.add(outcome.pendingRemoval)
                    is VaultImportOutcome.Failed -> failedCount++
                }
            }

            val updatedItems = repository.loadItems()
            if (movedCount > 0) {
                onPublicMediaChanged()
            }

            val message = when {
                needsConsent.isNotEmpty() -> null
                unremovable.isNotEmpty() -> null
                movedCount > 0 && duplicateCount > 0 ->
                    "Moved $movedCount file(s) to Vault ($duplicateCount duplicate skipped)"
                movedCount > 0 ->
                    "Moved $movedCount file(s) securely into Private Vault"
                duplicateCount > 0 ->
                    "Already in Private Vault ($duplicateCount duplicate skipped)"
                failedCount > 0 ->
                    "Could not transfer $failedCount file(s)"
                else -> null
            }

            _uiState.update {
                it.copy(
                    items = updatedItems,
                    transferProgress = null,
                    pendingOriginalRemovals = needsConsent,
                    unremovableOriginalItems = unremovable,
                    statusMessage = message
                )
            }
        }
    }

    fun buildBatchDeleteSender(removals: List<PendingOriginalRemoval>): IntentSender? {
        return repository.buildBatchDeleteIntentSender(removals)
    }

    fun onDeleteConsentCompleted(
        granted: Boolean,
        handledRemovals: List<PendingOriginalRemoval>,
        onPublicMediaChanged: () -> Unit
    ) {
        viewModelScope.launch {
            val remainingPending = _uiState.value.pendingOriginalRemovals.filterNot { p ->
                handledRemovals.any { it.vaultItemId == p.vaultItemId && it.sourceUri == p.sourceUri }
            }

            if (granted) {
                var allRemoved = true
                val stillBlocked = mutableListOf<PendingOriginalRemoval>()
                handledRemovals.forEach { rem ->
                    val ok = if (rem.isApi29Recoverable) {
                        repository.retryDeleteOriginal(rem)
                    } else {
                        true
                    }
                    if (!ok) {
                        allRemoved = false
                        stillBlocked.add(rem)
                    }
                }
                val updatedItems = repository.loadItems()
                onPublicMediaChanged()
                _uiState.update {
                    it.copy(
                        items = updatedItems,
                        pendingOriginalRemovals = remainingPending,
                        unremovableOriginalItems = it.unremovableOriginalItems + stillBlocked,
                        statusMessage = if (allRemoved && remainingPending.isEmpty() && stillBlocked.isEmpty()) {
                            "Original removed — files are now hidden inside Private Vault"
                        } else {
                            it.statusMessage
                        }
                    )
                }
            } else {
                // User declined OS delete prompt -> never silently leave unprotected duplicate;
                // prompt user to retry deletion or undo the move cleanly.
                _uiState.update {
                    it.copy(
                        pendingOriginalRemovals = remainingPending,
                        unremovableOriginalItems = it.unremovableOriginalItems + handledRemovals
                    )
                }
            }
        }
    }

    fun retryUnremovableWithConsent() {
        val retryable = _uiState.value.unremovableOriginalItems.filter { it.intentSender != null }
        val nonRetryable = _uiState.value.unremovableOriginalItems.filter { it.intentSender == null }
        if (retryable.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    pendingOriginalRemovals = it.pendingOriginalRemovals + retryable,
                    unremovableOriginalItems = nonRetryable
                )
            }
        }
    }

    /**
     * Rolls back vault copies whose originals could not be removed from public storage
     * so no unprotected duplicate copy is left behind.
     */
    fun undoUnremovedOriginals() {
        val toUndo = _uiState.value.unremovableOriginalItems
        if (toUndo.isEmpty()) return
        viewModelScope.launch {
            toUndo.forEach { rem ->
                repository.deleteItem(rem.vaultItemId)
                thumbnailCache.remove(rem.vaultItemId)
            }
            val items = repository.loadItems()
            _uiState.update {
                it.copy(
                    items = items,
                    unremovableOriginalItems = emptyList(),
                    statusMessage = "Transfer cancelled to prevent leaving an unprotected copy"
                )
            }
        }
    }

    fun renameItem(itemId: String, newName: String) {
        viewModelScope.launch {
            val updated = repository.renameItem(itemId, newName)
            if (updated != null) {
                val list = repository.loadItems()
                _uiState.update {
                    it.copy(items = list, statusMessage = "Renamed to ${updated.displayName}")
                }
            } else {
                _uiState.update { it.copy(statusMessage = "Please enter a valid file name") }
            }
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            val deleted = repository.deleteItem(itemId)
            thumbnailCache.remove(itemId)
            if (deleted) {
                val list = repository.loadItems()
                _uiState.update {
                    it.copy(items = list, statusMessage = "Deleted permanently from Private Vault")
                }
            }
        }
    }

    fun restoreItem(item: VaultItem, onPublicMediaChanged: () -> Unit) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    transferProgress = VaultTransferProgress(
                        title = "Restoring ${item.displayName}…",
                        currentIndex = 1,
                        totalCount = 1
                    )
                )
            }
            val ok = repository.restoreItemToDeviceStorage(item)
            if (ok) {
                thumbnailCache.remove(item.id)
                onPublicMediaChanged()
            }
            val list = repository.loadItems()
            _uiState.update {
                it.copy(
                    items = list,
                    transferProgress = null,
                    statusMessage = if (ok) {
                        "Restored to device storage (FAZA Restored)"
                    } else {
                        "Could not restore file to device storage"
                    }
                )
            }
        }
    }

    fun deleteItems(itemIds: Set<String>) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            var deletedCount = 0
            itemIds.forEach { id ->
                if (repository.deleteItem(id)) {
                    thumbnailCache.remove(id)
                    deletedCount++
                }
            }
            val list = repository.loadItems()
            _uiState.update {
                it.copy(
                    items = list,
                    statusMessage = if (deletedCount > 0) {
                        "Deleted $deletedCount item(s) permanently from Private Vault"
                    } else {
                        "Could not delete selected items"
                    }
                )
            }
        }
    }

    fun restoreItems(items: List<VaultItem>, onPublicMediaChanged: () -> Unit) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            var restoredCount = 0
            val total = items.size
            items.forEachIndexed { index, item ->
                _uiState.update {
                    it.copy(
                        transferProgress = VaultTransferProgress(
                            title = "Restoring ${index + 1} of $total…",
                            currentIndex = index + 1,
                            totalCount = total
                        )
                    )
                }
                if (repository.restoreItemToDeviceStorage(item)) {
                    thumbnailCache.remove(item.id)
                    restoredCount++
                }
            }
            if (restoredCount > 0) {
                onPublicMediaChanged()
            }
            val list = repository.loadItems()
            _uiState.update {
                it.copy(
                    items = list,
                    transferProgress = null,
                    statusMessage = when {
                        restoredCount == total -> "Restored $restoredCount file(s) to device storage (FAZA Restored)"
                        restoredCount > 0 -> "Restored $restoredCount of $total file(s) to device storage"
                        else -> "Could not restore selected files to device storage"
                    }
                )
            }
        }
    }

    suspend fun loadThumbnailBitmap(itemId: String): Bitmap? {
        if (_uiState.value.lockState != VaultLockState.UNLOCKED) return null
        thumbnailCache.get(itemId)?.let { return it }
        val bytes = repository.loadDecryptedThumbnailBytes(itemId) ?: return null
        val bmp = withContext(Dispatchers.Default) {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
        java.util.Arrays.fill(bytes, 0.toByte())
        if (bmp != null && _uiState.value.lockState == VaultLockState.UNLOCKED) {
            thumbnailCache.put(itemId, bmp)
        }
        return bmp
    }

    suspend fun loadFullImageBitmap(item: VaultItem): Bitmap? {
        if (_uiState.value.lockState != VaultLockState.UNLOCKED) return null
        return repository.loadDecryptedImageBitmap(item)
    }

    suspend fun loadTextPreview(item: VaultItem): String? {
        if (_uiState.value.lockState != VaultLockState.UNLOCKED) return null
        return repository.loadDecryptedTextPreview(item)
    }

    suspend fun preparePdfSessionFile(item: VaultItem): File? {
        if (_uiState.value.lockState != VaultLockState.UNLOCKED) return null
        return repository.prepareTemporarySessionFile(item)
    }

    fun clearSessionTempFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearTemporarySessionFiles()
        }
    }

    private fun startLockoutCountdown(initialSeconds: Int) {
        lockoutTickerJob?.cancel()
        lockoutTickerJob = viewModelScope.launch {
            var remaining = initialSeconds
            while (remaining > 0) {
                delay(1000L)
                val (nextRemaining, requirePasscode) = withContext(Dispatchers.IO) {
                    repository.securityManager.getLockoutRemainingSeconds() to
                        repository.securityManager.isPasscodeRequiredAfterLockout()
                }
                remaining = nextRemaining
                _uiState.update {
                    it.copy(
                        lockoutRemainingSeconds = remaining,
                        requirePasscodeAfterLockout = requirePasscode,
                        pinErrorMessage = if (remaining > 0) {
                            buildLockoutMessage(remaining, requirePasscode)
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }

    private fun buildLockoutMessage(remainingSeconds: Int, isDayLockout: Boolean): String {
        val formatted = formatVaultLockoutDuration(remainingSeconds)
        return if (isDayLockout || remainingSeconds > 180) {
            "Locked for 24 hours after 10 wrong attempts. Try again in $formatted."
        } else {
            "Vault locked. Wait $formatted."
        }
    }

    private fun clearSensitiveInMemoryData() {
        thumbnailCache.evictAll()
    }

    override fun onCleared() {
        lockoutTickerJob?.cancel()
        clearSensitiveInMemoryData()
        repository.clearTemporarySessionFiles()
        super.onCleared()
    }
}
