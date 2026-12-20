package com.example.ui.statussaver

import android.app.Activity
import android.os.Build
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.statussaver.StatusMediaFilter
import com.example.statussaver.StatusMediaItem
import com.example.statussaver.StatusMediaType
import com.example.statussaver.StatusSaverViewModel
import com.example.statussaver.StatusSourcePermissionState
import com.example.statussaver.StatusSourceTab
import com.example.statussaver.WhatsAppSource
import com.example.statussaver.formatStatusDuration
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.FazaImageLoader
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.FazaScanContext
import com.example.ui.components.formatFileSize
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily
import com.example.util.AndroidCompatHelper

val WhatsAppStatusGreen = Color(0xFF25D366)
private val WhatsAppGreen = WhatsAppStatusGreen
private val WhatsAppTeal = Color(0xFF128C7E)

/**
 * Custom WhatsApp-style segmented status ring icon with a subtle center save arrow.
 */
@Composable
fun WhatsAppStatusRingIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    ringColor: Color = WhatsAppGreen,
    centerColor: Color = ringColor
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = this.size.minDimension * 0.135f
        val inset = strokeWidth / 2f + 1f
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

        // Three iconic segmented status arcs
        val segmentSweep = 94f
        val starts = floatArrayOf(-78f, 42f, 162f)
        starts.forEach { startAngle ->
            drawArc(
                color = ringColor,
                startAngle = startAngle,
                sweepAngle = segmentSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
        }

        // Crisp center download arrow
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val arrowHalfH = this.size.minDimension * 0.20f
        val arrowWing = this.size.minDimension * 0.14f
        val arrowStroke = this.size.minDimension * 0.105f
        drawLine(
            color = centerColor,
            start = Offset(cx, cy - arrowHalfH),
            end = Offset(cx, cy + arrowHalfH),
            strokeWidth = arrowStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = centerColor,
            start = Offset(cx - arrowWing, cy + arrowHalfH - arrowWing),
            end = Offset(cx, cy + arrowHalfH),
            strokeWidth = arrowStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = centerColor,
            start = Offset(cx + arrowWing, cy + arrowHalfH - arrowWing),
            end = Offset(cx, cy + arrowHalfH),
            strokeWidth = arrowStroke,
            cap = StrokeCap.Round
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatusSaverScreen(
    viewModel: StatusSaverViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingSourceRequest by remember { mutableStateOf(WhatsAppSource.WHATSAPP) }
    var showFolderManagerSheet by remember { mutableStateOf(false) }
    var previewStartIndex by remember { mutableStateOf<Int?>(null) }

    BackHandler(enabled = previewStartIndex == null) {
        if (showFolderManagerSheet) {
            showFolderManagerSheet = false
        } else {
            onBack()
        }
    }

    // Automatic refresh & live directory monitoring whenever Status Saver is active
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onScreenActive(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.onScreenActive(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.onScreenActive(true)
        onDispose {
            viewModel.onScreenActive(false)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            viewModel.onFolderGranted(uri, pendingSourceRequest)
            showFolderManagerSheet = false
        }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshStatuses(silent = false)
    }

    val launchFolderPicker: (WhatsAppSource) -> Unit = { source ->
        pendingSourceRequest = source
        runCatching {
            folderPickerLauncher.launch(viewModel.buildFolderPickerIntent(source))
        }.onFailure {
            Toast.makeText(
                context,
                context.getString(R.string.status_saver_folder_picker_unavailable),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val stackDenseControls = metrics.isNarrowPhone || metrics.isLargeFont
        val statusGridColumns = metrics.adaptiveGridColumns(minCellWidth = 156.dp, minCols = 2, maxCols = 5)

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .navigationBarsPadding()
            ) {
                val activeSource = uiState.selectedSource
                val activePermissionState = uiState.activeSourcePermissionState

                // Header
                StatusSaverHeader(
                    activeSource = activeSource,
                    totalImages = uiState.imageCountForSource,
                    totalVideos = uiState.videoCountForSource,
                    isScanning = uiState.isScanning,
                    isActiveConnected = uiState.hasAccessForSelectedSource,
                    horizontalPadding = metrics.horizontalPadding,
                    onBack = onBack,
                    onRefresh = { viewModel.refreshStatuses(silent = false) },
                    onOpenFolders = { showFolderManagerSheet = !showFolderManagerSheet }
                )

                // Live Automatic Status Scanner Status Bar
                AutoScannerStatusBar(
                    autoScanEnabled = uiState.autoScanEnabled,
                    isWatching = uiState.isAutoScanWatching && uiState.hasAccessForSelectedSource,
                    isScanning = uiState.isScanning,
                    lastScannedAtMs = uiState.lastScannedAtMs,
                    onToggleAutoScan = viewModel::setAutoScanEnabled,
                    modifier = Modifier.padding(horizontal = metrics.horizontalPadding, vertical = 4.dp)
                )

                // Status Source Selector (WhatsApp / WhatsApp Business)
                StatusSourceSelectorCard(
                    selectedSource = activeSource,
                    whatsAppCount = uiState.whatsAppCount,
                    businessCount = uiState.whatsAppBusinessCount,
                    permissionStateFor = uiState::permissionStateFor,
                    onSelectSource = viewModel::selectStatusSource,
                    onManageFolders = { showFolderManagerSheet = !showFolderManagerSheet },
                    modifier = Modifier.padding(horizontal = metrics.horizontalPadding, vertical = 6.dp)
                )

                // Revoked Permission Recovery Banner (shown gracefully if Android revoked a folder grant)
                AnimatedVisibility(
                    visible = activeSource in uiState.revokedSources,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    RevokedAccessBanner(
                        revokedSources = listOf(activeSource),
                        stackReconnect = stackDenseControls,
                        onReconnect = { launchFolderPicker(activeSource) },
                        modifier = Modifier.padding(horizontal = metrics.horizontalPadding, vertical = 4.dp)
                    )
                }

                // Collapsible Folder Connection Manager Panel
                AnimatedVisibility(
                    visible = showFolderManagerSheet,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    FolderAccessPanel(
                        connectedSources = uiState.connectedSources,
                        connectedFolderPaths = uiState.connectedFolderPaths,
                        directAccessAvailable = uiState.directAccessAvailable,
                        permissionStateFor = uiState::permissionStateFor,
                        stackRowControls = stackDenseControls,
                        onConnectSource = launchFolderPicker,
                        onDisconnectSource = viewModel::disconnectFolder,
                        onRequestMediaPermission = {
                            mediaPermissionLauncher.launch(AndroidCompatHelper.requiredInitialMediaPermissions())
                        },
                        onClose = { showFolderManagerSheet = false },
                        modifier = Modifier.padding(horizontal = metrics.horizontalPadding, vertical = 6.dp)
                    )
                }

                // Secondary Compact Media Filter Chips (All Media / Photos / Videos) + Folders chip
                StatusMediaFilterRow(
                    selectedFilter = uiState.selectedMediaFilter,
                    allCount = uiState.itemsForSelectedSource.size,
                    imageCount = uiState.imageCountForSource,
                    videoCount = uiState.videoCountForSource,
                    onSelectFilter = viewModel::selectMediaFilter,
                    onOpenFolders = { showFolderManagerSheet = !showFolderManagerSheet },
                    modifier = Modifier.padding(horizontal = metrics.horizontalPadding, vertical = 4.dp)
                )

                // Main Content Area
                val activeItems = uiState.displayedItems
                when {
                    uiState.isScanning && !uiState.hasScannedOnce -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = metrics.horizontalPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            FazaLoadingScanScreen(
                                scanContext = FazaScanContext.STATUS_SAVER,
                                fullScreen = false,
                                testTag = "status_saver_scanning_state"
                            )
                        }
                    }

                    !uiState.hasAccessForSelectedSource -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = metrics.horizontalPadding, vertical = 12.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            StatusAccessOnboardingCard(
                                selectedSource = activeSource,
                                permissionState = activePermissionState,
                                stackSecondaryActions = stackDenseControls,
                                onConnectSelectedSource = { launchFolderPicker(activeSource) },
                                onPickManualFolder = { launchFolderPicker(activeSource) },
                                onGrantMediaAccess = {
                                    mediaPermissionLauncher.launch(AndroidCompatHelper.requiredInitialMediaPermissions())
                                },
                                modifier = Modifier.widthIn(max = 580.dp)
                            )
                        }
                    }

                    activeItems.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = metrics.horizontalPadding, vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            StatusEmptyTabState(
                                selectedSource = activeSource,
                                mediaFilter = uiState.selectedMediaFilter,
                                folderPath = uiState.connectedFolderPaths[activeSource] ?: activeSource.displayFolderPath,
                                stackButtons = stackDenseControls,
                                onRefresh = { viewModel.refreshStatuses(silent = false) },
                                onConnectFolder = { showFolderManagerSheet = true }
                            )
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(statusGridColumns),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("status_saver_grid"),
                            contentPadding = PaddingValues(
                                start = metrics.horizontalPadding,
                                end = metrics.horizontalPadding,
                                top = 8.dp,
                                bottom = 24.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(
                                items = activeItems,
                                key = { _, item -> item.dedupeKey }
                            ) { index, item ->
                                StatusMediaGridCard(
                                    item = item,
                                    isNewlyDetected = item.dedupeKey in uiState.newlyDetectedKeys,
                                    isSaving = item.id in uiState.savingItemIds,
                                    onPreview = { previewStartIndex = index },
                                    onSave = { viewModel.saveStatus(item) },
                                    onShare = {
                                        viewModel.shareStatus(item) { intent ->
                                            runCatching { context.startActivity(intent) }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Preview Modal (Photos + Videos)
        val startIndex = previewStartIndex
        val previewItems = uiState.displayedItems
        if (startIndex != null && previewItems.isNotEmpty()) {
            StatusFullScreenPreview(
                items = previewItems,
                initialIndex = startIndex.coerceIn(0, previewItems.lastIndex),
                savingItemIds = uiState.savingItemIds,
                onSave = { viewModel.saveStatus(it) },
                onShare = { item ->
                    viewModel.shareStatus(item) { intent ->
                        runCatching { context.startActivity(intent) }
                    }
                },
                onClose = { previewStartIndex = null }
            )
        }
    }
}

@Composable
private fun AutoScannerStatusBar(
    autoScanEnabled: Boolean,
    isWatching: Boolean,
    isScanning: Boolean,
    lastScannedAtMs: Long,
    onToggleAutoScan: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "auto_scanner_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val lastUpdatedLabel = remember(lastScannedAtMs) {
        if (lastScannedAtMs > 0L) {
            DateUtils.getRelativeTimeSpanString(
                lastScannedAtMs,
                System.currentTimeMillis(),
                DateUtils.SECOND_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
            ).toString()
        } else {
            null
        }
    }
    val toggleDesc = stringResource(R.string.status_saver_auto_scanner_toggle_desc)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (autoScanEnabled) {
            WhatsAppGreen.copy(alpha = 0.09f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (autoScanEnabled) {
                WhatsAppGreen.copy(alpha = 0.32f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("status_auto_scanner_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (autoScanEnabled) WhatsAppGreen.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = WhatsAppGreen,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoMode,
                        contentDescription = null,
                        tint = if (autoScanEnabled) WhatsAppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (autoScanEnabled && isWatching) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(WhatsAppGreen)
                        )
                    }
                    Text(
                        text = stringResource(
                            if (autoScanEnabled) R.string.status_saver_auto_scanner_title
                            else R.string.status_saver_auto_scanner_paused
                        ),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (autoScanEnabled) {
                        if (lastUpdatedLabel != null) {
                            "${stringResource(R.string.status_saver_auto_scanner_watching)} • $lastUpdatedLabel"
                        } else {
                            stringResource(R.string.status_saver_auto_scanner_watching)
                        }
                    } else {
                        stringResource(R.string.status_saver_auto_scanner_paused_desc)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Switch(
                checked = autoScanEnabled,
                onCheckedChange = onToggleAutoScan,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = WhatsAppGreen,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier
                    .semantics { contentDescription = toggleDesc }
                    .testTag("status_auto_scanner_switch")
            )
        }
    }
}

@Composable
private fun RevokedAccessBanner(
    revokedSources: List<WhatsAppSource>,
    stackReconnect: Boolean,
    onReconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = revokedSources.joinToString(" & ") { it.displayName }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("status_revoked_banner")
    ) {
        val reconnectButton: @Composable (Modifier) -> Unit = { btnMod ->
            Button(
                onClick = onReconnect,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppGreen,
                    contentColor = Color.Black
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = btnMod
                    .heightIn(min = 48.dp)
                    .testTag("status_reconnect_button")
            ) {
                Text(
                    text = stringResource(R.string.status_saver_reconnect),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (stackReconnect) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.status_saver_revoked_title),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.status_saver_revoked_desc, label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                reconnectButton(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.status_saver_revoked_title),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.status_saver_revoked_desc, label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                reconnectButton(Modifier)
            }
        }
    }
}

@Composable
private fun StatusSaverHeader(
    activeSource: WhatsAppSource,
    totalImages: Int,
    totalVideos: Int,
    isScanning: Boolean,
    isActiveConnected: Boolean,
    horizontalPadding: Dp,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFolders: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("status_saver_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = WhatsAppGreen.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.35f)),
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                WhatsAppStatusRingIcon(size = 24.dp, ringColor = WhatsAppGreen)
            }
        }

        Spacer(modifier = Modifier.width(11.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.status_saver_title),
                fontFamily = OutfitFontFamily,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (totalImages + totalVideos > 0) {
                    "${activeSource.shortBadge} • $totalImages photos • $totalVideos videos"
                } else if (isActiveConnected) {
                    "${activeSource.displayName} • ${stringResource(R.string.status_saver_ready_subtitle)}"
                } else {
                    "${activeSource.displayName} • ${stringResource(R.string.status_saver_perm_needed)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("status_saver_refresh_button")
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = WhatsAppGreen,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.status_saver_refresh_desc),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            IconButton(
                onClick = onOpenFolders,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("status_saver_folders_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = stringResource(R.string.status_saver_folders_desc),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Status Source radio selector setting card: lets users switch anytime between
 * WhatsApp and WhatsApp Business with clear permission indicators and live counts.
 */
@Composable
private fun StatusSourceSelectorCard(
    selectedSource: WhatsAppSource,
    whatsAppCount: Int,
    businessCount: Int,
    permissionStateFor: (WhatsAppSource) -> StatusSourcePermissionState,
    onSelectSource: (WhatsAppSource) -> Unit,
    onManageFolders: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("status_source_selector_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.status_saver_source_label),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.status_saver_source_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = onManageFolders,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("status_source_manage_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.status_saver_manage_action),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(WhatsAppSource.WHATSAPP, WhatsAppSource.WHATSAPP_BUSINESS).forEach { source ->
                    val selected = selectedSource == source
                    val permState = permissionStateFor(source)
                    val count = if (source == WhatsAppSource.WHATSAPP) whatsAppCount else businessCount
                    Surface(
                        onClick = { onSelectSource(source) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            WhatsAppGreen.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) WhatsAppGreen.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.RadioButton }
                            .testTag("status_source_radio_${source.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectSource(source) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = WhatsAppGreen,
                                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.size(48.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = source.displayName,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    PermissionStatusChip(state = permState)
                                }
                                Text(
                                    text = source.displayFolderPath,
                                    fontFamily = SplineSansMonoFamily,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    softWrap = true,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) {
                                    WhatsAppGreen.copy(alpha = 0.2f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Text(
                                    text = "$count",
                                    fontFamily = SplineSansMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) WhatsAppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusChip(state: StatusSourcePermissionState) {
    val (labelRes, tint) = when (state) {
        StatusSourcePermissionState.GRANTED -> R.string.status_saver_perm_connected to WhatsAppGreen
        StatusSourcePermissionState.REVOKED -> R.string.status_saver_perm_revoked to MaterialTheme.colorScheme.error
        StatusSourcePermissionState.FOLDER_MISSING -> R.string.status_saver_perm_missing to Color(0xFFF59E0B)
        StatusSourcePermissionState.APP_NOT_INSTALLED -> R.string.status_saver_perm_not_installed to MaterialTheme.colorScheme.onSurfaceVariant
        StatusSourcePermissionState.NOT_GRANTED -> R.string.status_saver_perm_needed to Color(0xFFF59E0B)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(0.75.dp, tint.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
            Text(
                text = stringResource(labelRes),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun StatusMediaFilterRow(
    selectedFilter: StatusMediaFilter,
    allCount: Int,
    imageCount: Int,
    videoCount: Int,
    onSelectFilter: (StatusMediaFilter) -> Unit,
    onOpenFolders: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusMediaFilter.entries.forEach { filter ->
            val selected = selectedFilter == filter
            val count = when (filter) {
                StatusMediaFilter.ALL -> allCount
                StatusMediaFilter.IMAGES -> imageCount
                StatusMediaFilter.VIDEOS -> videoCount
            }
            Surface(
                onClick = { onSelectFilter(filter) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) {
                    WhatsAppGreen.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                border = BorderStroke(
                    1.dp,
                    if (selected) WhatsAppGreen.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("status_media_filter_${filter.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (filter != StatusMediaFilter.ALL) {
                        Icon(
                            imageVector = if (filter == StatusMediaFilter.IMAGES) Icons.Rounded.Image else Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = if (selected) WhatsAppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "${filter.label} ($count)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) WhatsAppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Surface(
            onClick = onOpenFolders,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("status_connect_folders_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = stringResource(R.string.status_saver_folders_desc),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.status_saver_folders_chip),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun StatusMediaGridCard(
    item: StatusMediaItem,
    isNewlyDetected: Boolean,
    isSaving: Boolean,
    onPreview: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }
    val thumbRequest = remember(item.uriString, item.lastModifiedMs, item.sizeBytes) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(420)
            .precision(Precision.INEXACT)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCacheKey("status_thumb_${item.id}_${item.lastModifiedMs}")
            .diskCacheKey("status_thumb_${item.id}_${item.lastModifiedMs}")
            .build()
    }
    val relativeTime = remember(item.lastModifiedMs) {
        if (item.lastModifiedMs > 0L) {
            DateUtils.getRelativeTimeSpanString(
                item.lastModifiedMs,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
            ).toString()
        } else {
            ""
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            when {
                isNewlyDetected -> WhatsAppGreen.copy(alpha = 0.72f)
                item.isSaved -> WhatsAppGreen.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)
            }
        ),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("status_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Media Thumbnail Container (tap for full-screen preview)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.84f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onPreview)
                    .testTag("status_preview_trigger_${item.id}")
            ) {
                AsyncImage(
                    model = thumbRequest,
                    imageLoader = imageLoader,
                    contentDescription = "${item.source.displayName} ${item.mediaType.label}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle top & bottom gradient scrims for crisp badge legibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )

                // Top-Start: Source Badge (WA / WA Business) + Optional NEW Pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(0.75.dp, WhatsAppGreen.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = item.source.shortBadge,
                            color = WhatsAppGreen,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (isNewlyDetected) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = WhatsAppGreen
                        ) {
                            Text(
                                text = stringResource(R.string.status_saver_new_badge),
                                color = Color.Black,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Top-End: Media Type / Video Duration Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (item.mediaType == StatusMediaType.VIDEO) {
                                Icons.Rounded.Videocam
                            } else {
                                Icons.Rounded.Image
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (item.mediaType == StatusMediaType.VIDEO && item.durationMs > 0L) {
                                formatStatusDuration(item.durationMs)
                            } else {
                                item.extensionLabel
                            },
                            color = Color.White,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Center Play Indicator for Videos
                if (item.mediaType == StatusMediaType.VIDEO) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.54f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Preview video",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // Bottom-Start metadata (media type + relative time + size)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = relativeTime.ifBlank { item.mediaType.label },
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatFileSize(item.sizeBytes),
                        color = Color.White.copy(alpha = 0.80f),
                        fontFamily = SplineSansMonoFamily,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Bottom Action Bar: Save + Share
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onSave,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    color = if (item.isSaved) {
                        WhatsAppGreen.copy(alpha = 0.16f)
                    } else {
                        WhatsAppGreen
                    },
                    border = if (item.isSaved) {
                        BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.55f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("status_save_button_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (item.isSaved) Icons.Rounded.Check else Icons.Rounded.Download,
                                contentDescription = if (item.isSaved) "Saved" else "Save status",
                                tint = if (item.isSaved) WhatsAppGreen else Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (item.isSaved) {
                                    stringResource(R.string.status_saver_saved_label)
                                } else {
                                    stringResource(R.string.status_saver_save_label)
                                },
                                color = if (item.isSaved) WhatsAppGreen else Color.Black,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("status_share_button_${item.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.status_saver_share_desc),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusAccessOnboardingCard(
    selectedSource: WhatsAppSource,
    permissionState: StatusSourcePermissionState,
    stackSecondaryActions: Boolean,
    onConnectSelectedSource: () -> Unit,
    onPickManualFolder: () -> Unit,
    onGrantMediaAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMissingFolder = permissionState == StatusSourcePermissionState.FOLDER_MISSING
    val isNotInstalled = permissionState == StatusSourcePermissionState.APP_NOT_INSTALLED
    val titleText = when (permissionState) {
        StatusSourcePermissionState.FOLDER_MISSING ->
            stringResource(R.string.status_saver_source_folder_missing_title, selectedSource.displayName)
        StatusSourcePermissionState.APP_NOT_INSTALLED ->
            stringResource(R.string.status_saver_source_not_installed_title, selectedSource.displayName)
        else ->
            stringResource(R.string.status_saver_source_connect_title, selectedSource.displayName)
    }
    val descText = when (permissionState) {
        StatusSourcePermissionState.FOLDER_MISSING ->
            stringResource(R.string.status_saver_source_folder_missing_desc, selectedSource.displayName)
        StatusSourcePermissionState.APP_NOT_INSTALLED ->
            stringResource(R.string.status_saver_source_not_installed_desc, selectedSource.displayName)
        else ->
            stringResource(R.string.status_saver_source_connect_desc, selectedSource.displayName)
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("status_access_onboarding_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isMissingFolder || isNotInstalled) {
                        Color(0xFFF59E0B).copy(alpha = 0.14f)
                    } else {
                        WhatsAppGreen.copy(alpha = 0.16f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isMissingFolder || isNotInstalled) {
                            Color(0xFFF59E0B).copy(alpha = 0.45f)
                        } else {
                            WhatsAppGreen.copy(alpha = 0.4f)
                        }
                    ),
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isMissingFolder || isNotInstalled) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            WhatsAppStatusRingIcon(size = 30.dp, ringColor = WhatsAppGreen)
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = titleText,
                        fontFamily = OutfitFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    PermissionStatusChip(state = permissionState)
                    Text(
                        text = descText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Default .Statuses folder path helper
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.status_saver_folder_path_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = selectedSource.displayFolderPath,
                        fontFamily = SplineSansMonoFamily,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = WhatsAppGreen
                    )
                    Text(
                        text = stringResource(R.string.status_saver_steps_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onConnectSelectedSource,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppGreen,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("status_connect_selected_source_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.status_saver_grant_source_action, selectedSource.displayName),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                AdaptiveSplitOrStack(
                    shouldStack = stackSecondaryActions,
                    spacing = 8.dp,
                    first = { btnMod ->
                        OutlinedButton(
                            onClick = onPickManualFolder,
                            shape = RoundedCornerShape(14.dp),
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .testTag("status_pick_manual_folder_button")
                        ) {
                            Text(
                                text = stringResource(R.string.status_saver_select_folder_manually),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    second = { btnMod ->
                        OutlinedButton(
                            onClick = onGrantMediaAccess,
                            shape = RoundedCornerShape(14.dp),
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .testTag("status_grant_legacy_storage_button")
                        ) {
                            Text(
                                text = stringResource(R.string.status_saver_grant_storage),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
            } else {
                OutlinedButton(
                    onClick = onPickManualFolder,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("status_pick_manual_folder_button")
                ) {
                    Text(
                        text = stringResource(R.string.status_saver_select_folder_manually),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${stringResource(R.string.status_saver_privacy_note)} ${stringResource(R.string.status_saver_saved_preserved_note)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderAccessPanel(
    connectedSources: Set<WhatsAppSource>,
    connectedFolderPaths: Map<WhatsAppSource, String>,
    directAccessAvailable: Boolean,
    permissionStateFor: (WhatsAppSource) -> StatusSourcePermissionState,
    stackRowControls: Boolean,
    onConnectSource: (WhatsAppSource) -> Unit,
    onDisconnectSource: (WhatsAppSource) -> Unit,
    onRequestMediaPermission: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.status_saver_manage_folders_title),
                    fontFamily = OutfitFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close folder panel",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            listOf(WhatsAppSource.WHATSAPP, WhatsAppSource.WHATSAPP_BUSINESS).forEach { source ->
                val isConnected = source in connectedSources
                val permState = permissionStateFor(source)
                val pathLabel = connectedFolderPaths[source] ?: source.displayFolderPath
                val actionsRow: @Composable () -> Unit = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isConnected) {
                            OutlinedButton(
                                onClick = { onDisconnectSource(source) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Remove", fontSize = 12.sp)
                            }
                        }
                        Button(
                            onClick = { onConnectSource(source) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isConnected) MaterialTheme.colorScheme.surfaceContainerHigh else WhatsAppGreen,
                                contentColor = if (isConnected) MaterialTheme.colorScheme.onSurface else Color.Black
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (isConnected) "Change" else "Connect",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val infoBlock: @Composable (Modifier) -> Unit = { mod ->
                    Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = source.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            PermissionStatusChip(state = permState)
                        }
                        Text(
                            text = pathLabel,
                            fontFamily = SplineSansMonoFamily,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (stackRowControls) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isConnected) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = if (isConnected) WhatsAppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            infoBlock(Modifier.weight(1f))
                        }
                        actionsRow()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isConnected) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = if (isConnected) WhatsAppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        infoBlock(Modifier.weight(1f))
                        actionsRow()
                    }
                }
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && !directAccessAvailable) {
                OutlinedButton(
                    onClick = onRequestMediaPermission,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.status_saver_grant_storage), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun StatusEmptyTabState(
    selectedSource: WhatsAppSource,
    mediaFilter: StatusMediaFilter,
    folderPath: String,
    stackButtons: Boolean,
    onRefresh: () -> Unit,
    onConnectFolder: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .widthIn(max = 380.dp)
            .testTag("status_empty_state")
    ) {
        Surface(
            shape = CircleShape,
            color = WhatsAppGreen.copy(alpha = 0.14f),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when (mediaFilter) {
                        StatusMediaFilter.IMAGES -> Icons.Rounded.Image
                        StatusMediaFilter.VIDEOS -> Icons.Rounded.Videocam
                        StatusMediaFilter.ALL -> Icons.Rounded.AutoMode
                    },
                    contentDescription = null,
                    tint = WhatsAppGreen,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Text(
            text = when (mediaFilter) {
                StatusMediaFilter.IMAGES -> stringResource(R.string.status_saver_empty_images_title)
                StatusMediaFilter.VIDEOS -> stringResource(R.string.status_saver_empty_videos_title)
                StatusMediaFilter.ALL -> stringResource(R.string.status_saver_empty_source_title, selectedSource.displayName)
            },
            fontFamily = OutfitFontFamily,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.status_saver_empty_filtered_hint, selectedSource.displayName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = folderPath,
            fontFamily = SplineSansMonoFamily,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Ellipsis
        )
        AdaptiveSplitOrStack(
            shouldStack = stackButtons,
            spacing = 10.dp,
            first = { btnMod ->
                Button(
                    onClick = onRefresh,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = btnMod
                        .heightIn(min = 48.dp)
                        .testTag("status_empty_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scan Now",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            second = { btnMod ->
                OutlinedButton(
                    onClick = onConnectFolder,
                    shape = RoundedCornerShape(14.dp),
                    modifier = btnMod.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Folders",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        )
    }
}
