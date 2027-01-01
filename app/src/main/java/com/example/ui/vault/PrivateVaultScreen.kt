package com.example.ui.vault

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.Build
import android.os.CancellationSignal
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.rememberAdaptiveMetrics
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoOrganicShape
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveEmptyStateCard
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.FazaScanContext
import com.example.ui.components.FreshSelectionActionBar
import com.example.ui.components.FreshSelectionTopBar
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.SelectionBarAction
import com.example.ui.components.SelectionCheckBadge
import com.example.ui.components.TabPopUpContent
import com.example.ui.components.tabPopScale
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.formatDuration
import com.example.ui.theme.AccentEmeraldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.vault.PendingOriginalRemoval
import com.example.vault.VaultBiometricAvailability
import com.example.vault.VaultBiometricHelper
import com.example.vault.VaultFileCategory
import com.example.vault.VaultItem
import com.example.vault.VaultLockState
import com.example.vault.VaultSortOption
import com.example.vault.VaultViewMode
import com.example.viewmodel.PrivateVaultViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PrivateVaultScreen(
    viewModel: PrivateVaultViewModel,
    onPublicMediaChanged: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val activity = remember(context) { context.findVaultActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var activeViewerItem by remember { mutableStateOf<VaultItem?>(null) }
    var isAwaitingSystemPicker by remember { mutableStateOf(false) }
    var activeBiometricSignal by remember { mutableStateOf<CancellationSignal?>(null) }
    var activeConsentBatch by remember { mutableStateOf<List<PendingOriginalRemoval>>(emptyList()) }

    var showSearchBar by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showSettingsMenu by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicySheet by remember { mutableStateOf(false) }
    var itemToRename by remember { mutableStateOf<VaultItem?>(null) }
    var itemToDelete by remember { mutableStateOf<VaultItem?>(null) }
    var itemToRestore by remember { mutableStateOf<VaultItem?>(null) }

    // Multi-selection state
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchRestoreDialog by remember { mutableStateOf(false) }
    var showBatchDeleteDialog by remember { mutableStateOf(false) }

    val exitSelectionMode: () -> Unit = {
        isSelectionMode = false
        selectedItemIds = emptySet()
    }

    LaunchedEffect(uiState.lockState) {
        if (uiState.lockState != VaultLockState.UNLOCKED && isSelectionMode) {
            exitSelectionMode()
        }
    }

    // Hide Private Vault from Recents preview snapshots on Android 13+ without blacking out virtual/streaming displays
    DisposableEffect(activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { activity?.setRecentsScreenshotEnabled(false) }
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching { activity?.setRecentsScreenshotEnabled(true) }
            }
        }
    }

    // Automatically lock the vault when app goes to background (unless waiting on system file picker / OS consent)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !isAwaitingSystemPicker) {
                activeBiometricSignal?.cancel()
                activeBiometricSignal = null
                activeViewerItem = null
                viewModel.lockVault()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activeBiometricSignal?.cancel()
            activeBiometricSignal = null
            activeViewerItem = null
            viewModel.lockVault()
        }
    }

    // Refresh initial lock state on enter
    LaunchedEffect(Unit) {
        viewModel.refreshLockStatus()
    }

    // Toast feedback for vault actions
    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearStatusMessage()
        }
    }

    // Multi-file SAF document picker (zero extra storage permissions, direct delete support)
    val openDocumentsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        isAwaitingSystemPicker = false
        if (!uris.isNullOrEmpty()) {
            viewModel.importUris(uris, onPublicMediaChanged = onPublicMediaChanged)
        }
    }

    // Android 10 / 11+ OS consent dialog for permanently removing original files from public storage
    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        isAwaitingSystemPicker = false
        val batch = activeConsentBatch
        activeConsentBatch = emptyList()
        val granted = result.resultCode == Activity.RESULT_OK
        if (batch.isNotEmpty()) {
            viewModel.onDeleteConsentCompleted(
                granted = granted,
                handledRemovals = batch,
                onPublicMediaChanged = onPublicMediaChanged
            )
        }
    }

    // Automatically trigger system delete-original dialog when pending removals exist
    LaunchedEffect(uiState.pendingOriginalRemovals) {
        val pending = uiState.pendingOriginalRemovals
        if (pending.isNotEmpty() && activeConsentBatch.isEmpty()) {
            val batchable = pending.filter { it.mediaStoreUri != null }
            val batchSender = if (batchable.isNotEmpty()) viewModel.buildBatchDeleteSender(batchable) else null
            if (batchSender != null) {
                activeConsentBatch = batchable
                isAwaitingSystemPicker = true
                runCatching {
                    deleteConsentLauncher.launch(IntentSenderRequest.Builder(batchSender).build())
                }.onFailure {
                    isAwaitingSystemPicker = false
                    activeConsentBatch = emptyList()
                    viewModel.onDeleteConsentCompleted(false, batchable, onPublicMediaChanged)
                }
            } else {
                val first = pending.first()
                val sender = first.intentSender
                if (sender != null) {
                    activeConsentBatch = listOf(first)
                    isAwaitingSystemPicker = true
                    runCatching {
                        deleteConsentLauncher.launch(IntentSenderRequest.Builder(sender).build())
                    }.onFailure {
                        isAwaitingSystemPicker = false
                        activeConsentBatch = emptyList()
                        viewModel.onDeleteConsentCompleted(false, listOf(first), onPublicMediaChanged)
                    }
                } else {
                    viewModel.onDeleteConsentCompleted(false, listOf(first), onPublicMediaChanged)
                }
            }
        }
    }

    fun launchPicker(mimeTypes: Array<String>) {
        showAddSheet = false
        isAwaitingSystemPicker = true
        runCatching {
            openDocumentsLauncher.launch(mimeTypes)
        }.onFailure {
            isAwaitingSystemPicker = false
            Toast.makeText(context, "Unable to open file picker", Toast.LENGTH_SHORT).show()
        }
    }

    fun exitVault() {
        activeViewerItem = null
        viewModel.lockVault()
        onBack()
    }

    BackHandler {
        when {
            showPrivacyPolicySheet -> showPrivacyPolicySheet = false
            activeViewerItem != null -> activeViewerItem = null
            isSelectionMode -> exitSelectionMode()
            showSearchBar -> {
                showSearchBar = false
                viewModel.setSearchQuery("")
            }
            else -> exitVault()
        }
    }

    // 1. Loading / Lock / First-Time PIN Setup Gate
    if (uiState.lockState != VaultLockState.UNLOCKED) {
        if (uiState.lockState == VaultLockState.LOADING) {
            FazaLoadingScanScreen(
                scanContext = FazaScanContext.VAULT,
                fullScreen = true,
                testTag = "vault_loading_state"
            )
        } else {
            val biometricReady = uiState.lockState == VaultLockState.LOCKED &&
                uiState.biometricAvailability == VaultBiometricAvailability.AVAILABLE &&
                uiState.biometricEnabled &&
                uiState.lockoutRemainingSeconds == 0 &&
                !uiState.requirePasscodeAfterLockout

            PrivateVaultLockScreen(
                lockState = uiState.lockState,
                pinErrorMessage = uiState.pinErrorMessage,
                lockoutRemainingSeconds = uiState.lockoutRemainingSeconds,
                requirePasscodeAfterLockout = uiState.requirePasscodeAfterLockout,
                isAuthBusy = uiState.isAuthBusy,
                biometricReady = biometricReady,
                biometricLabel = uiState.biometricLabel,
                onCreatePin = viewModel::createPin,
                onVerifyPin = viewModel::unlockWithPin,
                onTriggerBiometric = {
                    val hostContext = activity ?: context
                    activeBiometricSignal?.cancel()
                    activeBiometricSignal = VaultBiometricHelper.promptAuthenticate(
                        context = hostContext,
                        title = "Unlock Private Vault",
                        subtitle = "Use ${uiState.biometricLabel} to access encrypted files",
                        negativeButtonText = "Use 4-Digit PIN",
                        onAuthenticated = {
                            activeBiometricSignal = null
                            viewModel.unlockWithBiometric()
                        },
                        onError = { msg ->
                            activeBiometricSignal = null
                            viewModel.reportBiometricError(msg)
                        }
                    )
                },
                onRecoverWithCode = viewModel::recoverPinWithCode,
                onWipeVault = { viewModel.wipeAndResetVault() },
                onClearError = viewModel::clearPinError,
                onOpenPrivacyPolicy = { showPrivacyPolicySheet = true },
                onBack = { exitVault() }
            )
        }

        uiState.newlyGeneratedRecoveryCode?.let { code ->
            RecoveryCodeModal(
                recoveryCode = code,
                onDismiss = viewModel::dismissRecoveryCode
            )
        }

        if (showPrivacyPolicySheet) {
            PrivateVaultPrivacyPolicySheet(
                onDismiss = { showPrivacyPolicySheet = false }
            )
        }
        return
    }

    // 2. Fullscreen In-Vault Media / File Viewer
    val currentViewer = activeViewerItem
    if (currentViewer != null) {
        PrivateVaultMediaViewer(
            item = currentViewer,
            viewModel = viewModel,
            onRestore = {
                activeViewerItem = null
                itemToRestore = it
            },
            onDelete = {
                activeViewerItem = null
                itemToDelete = it
            },
            onClose = { activeViewerItem = null }
        )
        return
    }

    // 3. Unlocked Private Vault Browser
    val filteredItems = remember(
        uiState.items,
        uiState.searchQuery,
        uiState.selectedCategory,
        uiState.sortOption
    ) {
        val query = uiState.searchQuery.trim().lowercase()
        val filtered = uiState.items.filter { item ->
            val matchesCategory = uiState.selectedCategory == null || item.category == uiState.selectedCategory
            val matchesQuery = query.isEmpty() ||
                item.displayName.lowercase().contains(query) ||
                item.formatLabel.lowercase().contains(query)
            matchesCategory && matchesQuery
        }
        when (uiState.sortOption) {
            VaultSortOption.NEWEST -> filtered.sortedByDescending { it.addedAtMs }
            VaultSortOption.NAME_ASC -> filtered.sortedBy { it.displayName.lowercase() }
            VaultSortOption.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
            VaultSortOption.TYPE -> filtered.sortedWith(
                compareBy<VaultItem> { it.category.ordinal }.thenBy { it.displayName.lowercase() }
            )
        }
    }

    LaunchedEffect(filteredItems) {
        val validIds = filteredItems.map { it.id }.toSet()
        if (selectedItemIds.any { it !in validIds }) {
            selectedItemIds = selectedItemIds.intersect(validIds)
        }
        if (filteredItems.isEmpty() && isSelectionMode) {
            isSelectionMode = false
        }
    }

    val selectedVaultItems = remember(filteredItems, selectedItemIds) {
        filteredItems.filter { it.id in selectedItemIds }
    }

    val palette = rememberVaultUiPalette()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.backgroundBrush)
    ) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (!isSelectionMode) {
                ExtendedFloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("vault_add_files_fab"),
                    icon = {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add files to vault")
                    },
                    text = {
                        Text(text = "Add Files", fontWeight = FontWeight.SemiBold)
                    }
                )
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .imePadding()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val gridColumnCount = metrics.adaptiveGridColumns(
            minCellWidth = 152.dp,
            minCols = if (metrics.isNarrowPhone && metrics.isExtraLargeFont) 1 else 2,
            maxCols = 4
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
        ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            if (isSelectionMode) {
                FreshSelectionTopBar(
                    selectedCount = selectedItemIds.size,
                    totalCount = filteredItems.size,
                    allSelected = filteredItems.isNotEmpty() && selectedItemIds.size == filteredItems.size,
                    onClearSelection = exitSelectionMode,
                    onToggleSelectAll = {
                        selectedItemIds = if (selectedItemIds.size == filteredItems.size) {
                            emptySet()
                        } else {
                            filteredItems.map { it.id }.toSet()
                        }
                    },
                    testTagPrefix = "vault",
                    includeStatusBarsPadding = false
                )
            } else {
            // Photos-style Clean Sticky Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VaultCircularAction(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    palette = palette,
                    testTag = "vault_back_button",
                    onClick = { exitVault() }
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    AutoFitText(
                        text = "Private Vault",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = com.example.ui.theme.BoldHeadingFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            letterSpacing = (-0.2).sp
                        ),
                        color = palette.inkPrimary,
                        minVisualSizeDp = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Encrypted • ${uiState.items.size} hidden files",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = OutfitFontFamily,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        ),
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .then(
                            if (metrics.availableWidth < 460.dp) {
                                Modifier
                                    .widthIn(max = (metrics.availableWidth * 0.45f).coerceAtLeast(156.dp))
                                    .horizontalScroll(rememberScrollState())
                            } else {
                                Modifier
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filteredItems.isNotEmpty()) {
                        VaultCircularAction(
                            icon = Icons.Rounded.Checklist,
                            contentDescription = stringResource(R.string.multi_select_enter_desc),
                            palette = palette,
                            testTag = "vault_select_mode_button",
                            onClick = {
                                isSelectionMode = true
                                selectedItemIds = emptySet()
                            }
                        )
                    }
                    VaultCircularAction(
                        icon = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search vault",
                        palette = palette,
                        testTag = "vault_search_toggle",
                        highlighted = showSearchBar,
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) viewModel.setSearchQuery("")
                        }
                    )
                    VaultCircularAction(
                        icon = if (uiState.viewMode == VaultViewMode.GRID) {
                            Icons.AutoMirrored.Rounded.ViewList
                        } else {
                            Icons.Rounded.GridView
                        },
                        contentDescription = "Switch view mode",
                        palette = palette,
                        testTag = "vault_view_mode_toggle",
                        onClick = viewModel::toggleViewMode
                    )
                    VaultCircularAction(
                        icon = Icons.Rounded.Lock,
                        contentDescription = "Lock vault",
                        palette = palette,
                        highlighted = true,
                        testTag = "vault_lock_now_button",
                        onClick = { viewModel.lockVault() }
                    )
                    Box {
                        VaultCircularAction(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "Vault settings",
                            palette = palette,
                            testTag = "vault_more_menu_button",
                            onClick = { showSettingsMenu = true }
                        )
                        DropdownMenu(
                            expanded = showSettingsMenu,
                            onDismissRequest = { showSettingsMenu = false }
                        ) {
                        DropdownMenuItem(
                            text = {
                                val statusLabel = when {
                                    uiState.biometricAvailability == VaultBiometricAvailability.UNAVAILABLE -> "Unavailable"
                                    uiState.biometricAvailability == VaultBiometricAvailability.NONE_ENROLLED -> "Not set up"
                                    uiState.biometricEnabled -> "On"
                                    else -> "Off"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${uiState.biometricLabel} Unlock",
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (uiState.biometricEnabled &&
                                            uiState.biometricAvailability == VaultBiometricAvailability.AVAILABLE
                                        ) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        }
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (uiState.biometricEnabled &&
                                                uiState.biometricAvailability == VaultBiometricAvailability.AVAILABLE
                                            ) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Fingerprint, contentDescription = null) },
                            onClick = {
                                showSettingsMenu = false
                                if (uiState.biometricAvailability != VaultBiometricAvailability.AVAILABLE) {
                                    // Surface helpful guidance toast instead of silently toggling off
                                    viewModel.setBiometricEnabled(true)
                                    return@DropdownMenuItem
                                }
                                val wantEnable = !uiState.biometricEnabled
                                if (wantEnable) {
                                    isAwaitingSystemPicker = true
                                    activeBiometricSignal?.cancel()
                                    activeBiometricSignal = VaultBiometricHelper.promptAuthenticate(
                                        context = activity ?: context,
                                        title = "Enable ${uiState.biometricLabel} Unlock",
                                        subtitle = "Verify once to allow biometric unlock for Private Vault",
                                        negativeButtonText = "Cancel",
                                        onAuthenticated = {
                                            activeBiometricSignal = null
                                            isAwaitingSystemPicker = false
                                            viewModel.setBiometricEnabled(true)
                                        },
                                        onError = { msg ->
                                            activeBiometricSignal = null
                                            isAwaitingSystemPicker = false
                                            if (!msg.isNullOrBlank()) {
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                } else {
                                    viewModel.setBiometricEnabled(false)
                                }
                            },
                            modifier = Modifier.testTag("vault_toggle_biometric_menu_item")
                        )
                        DropdownMenuItem(
                            text = { Text("Change 4-Digit PIN") },
                            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                            onClick = {
                                showSettingsMenu = false
                                showChangePinDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.vault_privacy_policy_menu_label)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PrivacyTip,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showSettingsMenu = false
                                showPrivacyPolicySheet = true
                            },
                            modifier = Modifier.testTag("vault_privacy_policy_menu_item")
                        )
                        DropdownMenuItem(
                            text = { Text("Lock Vault Now") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            onClick = {
                                showSettingsMenu = false
                                viewModel.lockVault()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Reset & Erase Vault", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteForever,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                showSettingsMenu = false
                                showWipeConfirmDialog = true
                            }
                        )
                        }
                    }
                }
            }
            }

            // Optional Search Field
            if (showSearchBar) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    placeholder = { Text("Search private files…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding)
                        .padding(vertical = 10.dp)
                        .testTag("vault_search_input")
                )
            }

            // Photos-style Shortcut Category Cards + "All Files" Section Header & Sort Control
            if (uiState.items.isNotEmpty()) {
                val activeCategories = remember(uiState.items) {
                    VaultFileCategory.entries.mapNotNull { cat ->
                        val cnt = uiState.items.count { it.category == cat }
                        if (cnt > 0) cat to cnt else null
                    }
                }
                if (activeCategories.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = metrics.horizontalPadding, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        activeCategories.forEach { (category, count) ->
                            val isSelected = uiState.selectedCategory == category
                            VaultShortcutCard(
                                label = category.label,
                                icon = categoryIcon(category),
                                countBadge = count,
                                selected = isSelected,
                                palette = palette,
                                testTag = "vault_shortcut_${category.name.lowercase()}",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    viewModel.setSelectedCategory(
                                        if (isSelected) null else category
                                    )
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = metrics.horizontalPadding,
                            end = metrics.horizontalPadding,
                            top = 10.dp,
                            bottom = 4.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (uiState.selectedCategory == null) {
                                "All Files (${uiState.items.size})"
                            } else {
                                "${uiState.selectedCategory?.label} (${filteredItems.size})"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.selectedCategory != null) {
                            TextButton(
                                onClick = { viewModel.setSelectedCategory(null) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "All",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = palette.primary
                                )
                            }
                        }
                    }

                    Box {
                        Surface(
                            onClick = { showSortMenu = true },
                            shape = RoundedCornerShape(999.dp),
                            color = palette.chipBg,
                            border = BorderStroke(1.dp, palette.border),
                            shadowElevation = if (palette.isDark) 0.dp else 1.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("vault_sort_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = "Sort files",
                                    tint = palette.inkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                AutoFitText(
                                    text = "Sort",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = palette.inkPrimary,
                                    minVisualSizeDp = 7.5.dp
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            VaultSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (uiState.sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                            color = if (uiState.sortOption == option) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    },
                                    onClick = {
                                        showSortMenu = false
                                        viewModel.setSortOption(option)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Main Vault Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    uiState.items.isEmpty() -> {
                        VaultEmptyState(
                            onAddVideo = { launchPicker(arrayOf("video/*")) },
                            onAddAudio = { launchPicker(arrayOf("audio/*")) },
                            onAddImage = { launchPicker(arrayOf("image/*")) },
                            onAddAny = { launchPicker(arrayOf("*/*")) },
                            onOpenPrivacyPolicy = { showPrivacyPolicySheet = true }
                        )
                    }

                    filteredItems.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(metrics.horizontalPadding * 1.5f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "No matching private files",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Try a different search term or category filter.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    else -> {
                        TabPopUpContent(
                            targetState = (uiState.selectedCategory?.name ?: "ALL") to uiState.viewMode,
                            modifier = Modifier.fillMaxSize(),
                            label = "vault_category_tab_pop_up"
                        ) { (_, activeViewMode) ->
                            if (activeViewMode == VaultViewMode.GRID) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(gridColumnCount),
                                    contentPadding = PaddingValues(
                                        start = metrics.horizontalPadding,
                                        end = metrics.horizontalPadding,
                                        top = 8.dp,
                                        bottom = 96.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredItems, key = { it.id }) { item ->
                                        val isSelected = item.id in selectedItemIds
                                        VaultGridCard(
                                            item = item,
                                            viewModel = viewModel,
                                            selectionMode = isSelectionMode,
                                            selected = isSelected,
                                            onOpen = {
                                                if (isSelectionMode) {
                                                    selectedItemIds = if (isSelected) {
                                                        selectedItemIds - item.id
                                                    } else {
                                                        selectedItemIds + item.id
                                                    }
                                                } else {
                                                    activeViewerItem = item
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                isSelectionMode = true
                                                selectedItemIds = if (isSelected) {
                                                    selectedItemIds - item.id
                                                } else {
                                                    selectedItemIds + item.id
                                                }
                                            },
                                            onRename = { itemToRename = item },
                                            onRestore = { itemToRestore = item },
                                            onDelete = { itemToDelete = item }
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(
                                        start = metrics.horizontalPadding,
                                        end = metrics.horizontalPadding,
                                        top = 8.dp,
                                        bottom = 96.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredItems, key = { it.id }) { item ->
                                        val isSelected = item.id in selectedItemIds
                                        VaultListRow(
                                            item = item,
                                            viewModel = viewModel,
                                            selectionMode = isSelectionMode,
                                            selected = isSelected,
                                            onOpen = {
                                                if (isSelectionMode) {
                                                    selectedItemIds = if (isSelected) {
                                                        selectedItemIds - item.id
                                                    } else {
                                                        selectedItemIds + item.id
                                                    }
                                                } else {
                                                    activeViewerItem = item
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                isSelectionMode = true
                                                selectedItemIds = if (isSelected) {
                                                    selectedItemIds - item.id
                                                } else {
                                                    selectedItemIds + item.id
                                                }
                                            },
                                            onRename = { itemToRename = item },
                                            onRestore = { itemToRestore = item },
                                            onDelete = { itemToDelete = item }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Encryption / Restore Transfer Progress Overlay
                uiState.transferProgress?.let { progress ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.65f))
                            .clickable(enabled = false) {},
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .padding(metrics.horizontalPadding)
                                .widthIn(max = 420.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 24.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = progress.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "File ${progress.currentIndex} of ${progress.totalCount} • Verifying AES-256 integrity",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        FreshSelectionActionBar(
            visible = isSelectionMode,
            actions = listOf(
                SelectionBarAction(
                    id = "restore",
                    label = stringResource(R.string.multi_select_action_restore),
                    icon = Icons.Rounded.DriveFileMove,
                    enabled = selectedVaultItems.isNotEmpty(),
                    onClick = { showBatchRestoreDialog = true }
                ),
                SelectionBarAction(
                    id = "delete",
                    label = stringResource(R.string.multi_select_action_delete),
                    icon = Icons.Rounded.DeleteOutline,
                    isDestructive = true,
                    enabled = selectedItemIds.isNotEmpty(),
                    onClick = { showBatchDeleteDialog = true }
                )
            ),
            testTagPrefix = "vault",
            includeNavigationBarsPadding = true,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        }
        }
    }
    }

    // Recovery Code Modal (shown once after PIN setup)
    uiState.newlyGeneratedRecoveryCode?.let { code ->
        RecoveryCodeModal(
            recoveryCode = code,
            onDismiss = viewModel::dismissRecoveryCode
        )
    }

    // Add Files Bottom Sheet
    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = palette.cardSolid
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .displayCutoutPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Move Files to Private Vault",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Selected files are encrypted into app-private storage, verified, and removed from public folders & MediaStore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    AddFileOptionRow(
                        title = "Add Videos",
                        subtitle = "MP4, MKV, AVI, MOV & more — hidden from Home & galleries",
                        icon = Icons.Rounded.Videocam,
                        onClick = { launchPicker(arrayOf("video/*")) },
                        testTag = "vault_add_videos_option"
                    )
                    AddFileOptionRow(
                        title = "Add Audio",
                        subtitle = "MP3, M4A, WAV, FLAC & voice recordings",
                        icon = Icons.Rounded.Audiotrack,
                        onClick = { launchPicker(arrayOf("audio/*")) },
                        testTag = "vault_add_audio_option"
                    )
                    AddFileOptionRow(
                        title = "Add Images",
                        subtitle = "JPG, PNG, WEBP, HEIC photos — hidden from galleries",
                        icon = Icons.Rounded.Image,
                        onClick = { launchPicker(arrayOf("image/*")) },
                        testTag = "vault_add_images_option"
                    )
                    AddFileOptionRow(
                        title = "Add Other Files",
                        subtitle = "PDF, documents, notes & any supported file",
                        icon = Icons.Rounded.InsertDriveFile,
                        onClick = { launchPicker(arrayOf("*/*")) },
                        testTag = "vault_add_other_option"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    // Safety dialog when an original file could not be removed or OS consent was declined
    if (uiState.unremovableOriginalItems.isNotEmpty()) {
        val blocked = uiState.unremovableOriginalItems
        val canRetryConsent = blocked.any { it.intentSender != null }
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Original File Still Public") },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = if (canRetryConsent) {
                            "Android requires your permission to permanently remove ${blocked.size} original file(s) from public device folders. Retry removal to hide them completely, or undo the move so no unprotected copy remains."
                        } else {
                            "The selected storage provider did not permit deleting the original for ${blocked.size} file(s). To ensure no unprotected copy is left exposed, choose Undo Move or select files from local device storage."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = viewModel::undoUnremovedOriginals,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vault_undo_unremoved_button")
                ) {
                    Text("Undo Move", maxLines = 2)
                }
            },
            confirmButton = {
                if (canRetryConsent) {
                    Button(
                        onClick = viewModel::retryUnremovableWithConsent,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vault_retry_delete_original_button")
                    ) {
                        Text("Remove Original", maxLines = 2)
                    }
                } else {
                    Button(
                        onClick = viewModel::undoUnremovedOriginals,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel & Remove Vault Copy", maxLines = 2)
                    }
                }
            }
        )
    }

    // Change PIN Dialog
    if (showChangePinDialog) {
        ChangePinDialog(
            onDismiss = { showChangePinDialog = false },
            onChangePin = viewModel::changePin
        )
    }

    // Wipe & Reset Confirmation Dialog
    if (showWipeConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Erase & Reset Vault?") },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "All ${uiState.items.size} encrypted file(s) and your vault PIN will be permanently deleted. This cannot be undone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showWipeConfirmDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirmDialog = false
                        viewModel.wipeAndResetVault()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Erase All", maxLines = 1)
                }
            }
        )
    }

    // Rename File Dialog
    itemToRename?.let { target ->
        val initialBaseName = remember(target.id) {
            if (target.extension.isNotBlank() &&
                target.displayName.endsWith(".${target.extension}", ignoreCase = true) &&
                target.displayName.length > target.extension.length + 1
            ) {
                target.displayName.dropLast(target.extension.length + 1)
            } else {
                target.displayName
            }
        }
        var draftName by remember(target.id) { mutableStateOf(initialBaseName) }
        AlertDialog(
            onDismissRequest = { itemToRename = null },
            title = { Text("Rename File") },
            text = {
                Box(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                ) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text("File name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { itemToRename = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val next = draftName.trim()
                        if (next.isNotEmpty()) {
                            viewModel.renameItem(target.id, next)
                            itemToRename = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Rename", maxLines = 1)
                }
            }
        )
    }

    // Restore to Device Confirmation
    itemToRestore?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToRestore = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DriveFileMove,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Restore to Device Storage?") },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "\"${target.displayName}\" will be decrypted back into your device's FAZA Restored folder and removed from Private Vault.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { itemToRestore = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        itemToRestore = null
                        viewModel.restoreItem(target, onPublicMediaChanged = onPublicMediaChanged)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Restore", maxLines = 1)
                }
            }
        )
    }

    // Delete Permanently Confirmation
    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete Permanently?") },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Permanently erase \"${target.displayName}\" from Private Vault? This cannot be undone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { itemToDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        itemToDelete = null
                        viewModel.deleteItem(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete", maxLines = 1)
                }
            }
        )
    }

    // Batch Restore Confirmation Dialog
    if (showBatchRestoreDialog && selectedVaultItems.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBatchRestoreDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DriveFileMove,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Restore ${selectedVaultItems.size} file(s)?") },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Selected encrypted files will be decrypted back to your device's FAZA Restored folder and removed from Private Vault.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBatchRestoreDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val batch = selectedVaultItems.toList()
                        showBatchRestoreDialog = false
                        exitSelectionMode()
                        viewModel.restoreItems(batch, onPublicMediaChanged = onPublicMediaChanged)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Restore All", maxLines = 1)
                }
            }
        )
    }

    // Batch Delete Confirmation Dialog
    if (showBatchDeleteDialog && selectedItemIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete ${selectedItemIds.size} file(s) permanently?") },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Permanently erase ${selectedItemIds.size} selected item(s) from Private Vault? This cannot be undone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBatchDeleteDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ids = selectedItemIds.toSet()
                        showBatchDeleteDialog = false
                        exitSelectionMode()
                        viewModel.deleteItems(ids)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete All", maxLines = 1)
                }
            }
        )
    }

    // Private Vault Privacy & Policy Sheet
    if (showPrivacyPolicySheet) {
        PrivateVaultPrivacyPolicySheet(
            onDismiss = { showPrivacyPolicySheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultEmptyState(
    onAddVideo: () -> Unit,
    onAddAudio: () -> Unit,
    onAddImage: () -> Unit,
    onAddAny: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    val palette = rememberVaultUiPalette()
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val stackTiles = metrics.isNarrowPhone && metrics.isLargeFont
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    shadowElevation = if (palette.isDark) 0.dp else 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.65f else 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(17.dp))
                                    .background(palette.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Private Vault",
                                    tint = palette.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.primaryContainer.copy(alpha = if (palette.isDark) 0.55f else 0.72f)
                        ) {
                            Text(
                                text = "AES-256 Encrypted • Offline",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Text(
                            text = "Your Private Vault is Empty",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.inkPrimary,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Move videos, audio, photos, or documents here to encrypt them with Android Keystore AES-256 and hide them from device folders & galleries.",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = OutfitFontFamily),
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.primaryContainer.copy(alpha = if (palette.isDark) 0.45f else 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "AES-256",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onPrimaryContainer
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.primaryContainer.copy(alpha = if (palette.isDark) 0.45f else 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "No MediaStore Index",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Photos-style Shortcut Cards for quick adding
                AdaptiveSplitOrStack(
                    shouldStack = stackTiles,
                    spacing = 12.dp,
                    first = { mod ->
                        VaultShortcutCard(
                            label = "Add Videos",
                            icon = Icons.Rounded.Videocam,
                            palette = palette,
                            onClick = onAddVideo,
                            modifier = mod
                        )
                    },
                    second = { mod ->
                        VaultShortcutCard(
                            label = "Add Images",
                            icon = Icons.Rounded.Image,
                            palette = palette,
                            onClick = onAddImage,
                            modifier = mod
                        )
                    }
                )
                AdaptiveSplitOrStack(
                    shouldStack = stackTiles,
                    spacing = 12.dp,
                    first = { mod ->
                        VaultShortcutCard(
                            label = "Add Audio",
                            icon = Icons.Rounded.Audiotrack,
                            palette = palette,
                            onClick = onAddAudio,
                            modifier = mod
                        )
                    },
                    second = { mod ->
                        VaultShortcutCard(
                            label = "Add Files",
                            icon = Icons.Rounded.Description,
                            palette = palette,
                            onClick = onAddAny,
                            modifier = mod
                        )
                    }
                )

                Surface(
                    onClick = onOpenPrivacyPolicy,
                    shape = RoundedCornerShape(999.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    shadowElevation = if (palette.isDark) 0.dp else 1.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vault_empty_privacy_policy_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = stringResource(R.string.vault_privacy_policy_title),
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.vault_privacy_policy_button_label),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = OutfitFontFamily),
                            fontWeight = FontWeight.Medium,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .tabPopScale(selected = selected)
    ) {
        Box(contentAlignment = Alignment.Center) {
            AutoFitText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                minVisualSizeDp = 7.5.dp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultGridCard(
    item: VaultItem,
    viewModel: PrivateVaultViewModel,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onOpen: () -> Unit,
    onLongClick: () -> Unit = {},
    onRename: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    var thumbBitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    val palette = rememberVaultUiPalette()

    LaunchedEffect(item.id, item.hasThumbnail) {
        if (item.hasThumbnail) {
            thumbBitmap = viewModel.loadThumbnailBitmap(item.id)
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) palette.primaryContainer.copy(alpha = 0.42f) else palette.card,
        shadowElevation = if (palette.isDark) 0.dp else 2.dp,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) palette.primary else palette.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onLongClick
            )
            .testTag("vault_item_grid_${item.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                    .aspectRatio(1.08f)
                    .clip(RoundedCornerShape(17.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = categoryIcon(item.category),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        modifier = Modifier.size(34.dp)
                    )
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.primary.copy(alpha = 0.2f))
                    )
                }

                // Video play emblem
                if (item.category == VaultFileCategory.VIDEO) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Format chip top-left
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = item.formatLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                if (selectionMode) {
                    SelectionCheckBadge(
                        selected = selected,
                        onMediaOverlay = true,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    )
                }

                // Duration chip bottom-right
                if (item.durationMs > 0L) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = formatDuration(item.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AutoFitText(
                        text = item.displayName,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkPrimary,
                        minVisualSizeDp = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatVaultFileSize(item.sizeBytes),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily),
                        color = palette.inkSecondary,
                        maxLines = 1
                    )
                }

                if (!selectionMode) {
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "File options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        VaultItemOverflowMenu(
                            expanded = showMenu,
                            onDismiss = { showMenu = false },
                            onOpen = onOpen,
                            onRename = onRename,
                            onRestore = onRestore,
                            onDelete = onDelete
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultListRow(
    item: VaultItem,
    viewModel: PrivateVaultViewModel,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onOpen: () -> Unit,
    onLongClick: () -> Unit = {},
    onRename: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    var thumbBitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    val palette = rememberVaultUiPalette()

    LaunchedEffect(item.id, item.hasThumbnail) {
        if (item.hasThumbnail) {
            thumbBitmap = viewModel.loadThumbnailBitmap(item.id)
        }
    }

    val metaLine = buildString {
        append(item.formatLabel)
        append(" • ")
        append(formatVaultFileSize(item.sizeBytes))
        if (item.durationMs > 0L) {
            append(" • ")
            append(formatDuration(item.durationMs))
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) palette.primaryContainer.copy(alpha = 0.42f) else palette.card,
        shadowElevation = if (palette.isDark) 0.dp else 1.5.dp,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) palette.primary else palette.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onLongClick
            )
            .testTag("vault_item_list_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = if (selectionMode) 14.dp else 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = categoryIcon(item.category),
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                AutoFitText(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = palette.inkPrimary,
                    minVisualSizeDp = 8.5.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(2.dp))
                AutoFitText(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = palette.inkSecondary,
                    minVisualSizeDp = 7.5.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (selectionMode) {
                SelectionCheckBadge(selected = selected)
            } else {
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "File options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    VaultItemOverflowMenu(
                        expanded = showMenu,
                        onDismiss = { showMenu = false },
                        onOpen = onOpen,
                        onRename = onRename,
                        onRestore = onRestore,
                        onDelete = onDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultItemOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Open / Play") },
            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
            onClick = { onDismiss(); onOpen() }
        )
        DropdownMenuItem(
            text = { Text("Rename") },
            leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
            onClick = { onDismiss(); onRename() }
        )
        DropdownMenuItem(
            text = { Text("Restore to Device") },
            leadingIcon = { Icon(Icons.Rounded.DriveFileMove, contentDescription = null) },
            onClick = { onDismiss(); onRestore() }
        )
        DropdownMenuItem(
            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
            leadingIcon = {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            onClick = { onDismiss(); onDelete() }
        )
    }
}

@Composable
private fun AddFileOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = rememberVaultUiPalette()
    VaultMoreMenuRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        palette = palette,
        onClick = onClick,
        testTag = testTag
    )
}

private fun categoryIcon(category: VaultFileCategory): ImageVector = when (category) {
    VaultFileCategory.VIDEO -> Icons.Rounded.Videocam
    VaultFileCategory.AUDIO -> Icons.Rounded.Audiotrack
    VaultFileCategory.IMAGE -> Icons.Rounded.Image
    VaultFileCategory.OTHER -> Icons.Rounded.Description
}

private tailrec fun Context.findVaultActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findVaultActivity()
    else -> null
}
