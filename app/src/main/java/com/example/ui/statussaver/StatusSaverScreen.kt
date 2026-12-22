package com.example.ui.statussaver

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.statussaver.StatusMainTab
import com.example.statussaver.StatusSaverViewModel
import com.example.statussaver.WhatsAppSource
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.FazaScanContext
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.OutfitFontFamily
import com.example.util.AndroidCompatHelper

val WhatsAppStatusGreen = Color(0xFF25D366)

@Composable
fun WhatsAppStatusRingIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    ringColor: Color = WhatsAppStatusGreen,
    centerColor: Color = ringColor
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = this.size.minDimension * 0.135f
        val inset = strokeWidth / 2f + 1f
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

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
    var showSourcePickerDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showDisclaimerReviewDialog by remember { mutableStateOf(false) }
    var previewStartIndex by remember { mutableStateOf<Int?>(null) }

    BackHandler(enabled = previewStartIndex == null) {
        when {
            showSourcePickerDialog -> showSourcePickerDialog = false
            showInfoDialog -> showInfoDialog = false
            showDisclaimerReviewDialog -> showDisclaimerReviewDialog = false
            showFolderManagerSheet -> showFolderManagerSheet = false
            else -> onBack()
        }
    }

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

    val displayedItems = remember(uiState) {
        if (uiState.selectedMainTab == StatusMainTab.SAVED) {
            uiState.displayedSavedItems
        } else {
            uiState.displayedItems
        }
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

                // Top Bar matching the screenshot layout & app Material 3 theme
                StatusSaverTopBar(
                    selectedSource = activeSource,
                    isScanning = uiState.isScanning,
                    horizontalPadding = metrics.horizontalPadding,
                    onBack = onBack,
                    onOpenSourcePicker = { showSourcePickerDialog = true },
                    onOpenInfo = { showInfoDialog = true },
                    onRefresh = { viewModel.refreshStatuses(silent = false) }
                )

                // Equal-width Recent | Saved Tab Strip matching screenshot
                StatusMainTabRow(
                    selectedTab = uiState.selectedMainTab,
                    onSelectTab = viewModel::selectMainTab
                )

                // Compact Options Strip preserving All Media / Photos / Videos / Auto-Scan / Folders
                StatusOptionsFilterStrip(
                    selectedFilter = uiState.selectedMediaFilter,
                    allCount = uiState.activeFilterAllCount,
                    imageCount = uiState.activeFilterImageCount,
                    videoCount = uiState.activeFilterVideoCount,
                    autoScanEnabled = uiState.autoScanEnabled,
                    isAutoScanWatching = uiState.isAutoScanWatching && uiState.hasAccessForSelectedSource,
                    isFoldersOpen = showFolderManagerSheet,
                    onSelectFilter = viewModel::selectMediaFilter,
                    onToggleAutoScan = { viewModel.setAutoScanEnabled(!uiState.autoScanEnabled) },
                    onOpenFolders = { showFolderManagerSheet = !showFolderManagerSheet },
                    modifier = Modifier.padding(horizontal = metrics.horizontalPadding, vertical = 8.dp)
                )

                // Revoked Permission Recovery Banner
                AnimatedVisibility(
                    visible = activeSource in uiState.revokedSources &&
                        uiState.selectedMainTab == StatusMainTab.RECENT,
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
                        modifier = Modifier.padding(horizontal = metrics.horizontalPadding, vertical = 4.dp)
                    )
                }

                // Main Content Area
                when {
                    uiState.selectedMainTab == StatusMainTab.RECENT &&
                        uiState.isScanning &&
                        !uiState.hasScannedOnce -> {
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

                    uiState.selectedMainTab == StatusMainTab.RECENT &&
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

                    displayedItems.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = metrics.horizontalPadding, vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            StatusEmptyTabState(
                                mainTab = uiState.selectedMainTab,
                                mediaFilter = uiState.selectedMediaFilter,
                                stackButtons = stackDenseControls,
                                onRefresh = { viewModel.refreshStatuses(silent = false) },
                                onSecondaryAction = {
                                    if (uiState.selectedMainTab == StatusMainTab.SAVED) {
                                        viewModel.selectMainTab(StatusMainTab.RECENT)
                                    } else {
                                        showFolderManagerSheet = true
                                    }
                                }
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
                                top = 4.dp,
                                bottom = 24.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(
                                items = displayedItems,
                                key = { _, item -> item.dedupeKey }
                            ) { index, item ->
                                StatusMediaGridCard(
                                    item = item,
                                    isNewlyDetected = uiState.selectedMainTab == StatusMainTab.RECENT &&
                                        item.dedupeKey in uiState.newlyDetectedKeys,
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
        if (startIndex != null && displayedItems.isNotEmpty()) {
            StatusFullScreenPreview(
                items = displayedItems,
                initialIndex = startIndex.coerceIn(0, displayedItems.lastIndex),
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

        // Screenshot 1: Disclaimer Dialog
        if (!uiState.isDisclaimerAccepted || showDisclaimerReviewDialog) {
            StatusDisclaimerDialog(
                canDismissByBack = uiState.isDisclaimerAccepted,
                onProceed = {
                    viewModel.acceptDisclaimer()
                    showDisclaimerReviewDialog = false
                },
                onGoBack = {
                    if (showDisclaimerReviewDialog && uiState.isDisclaimerAccepted) {
                        showDisclaimerReviewDialog = false
                    } else {
                        onBack()
                    }
                }
            )
        }

        // Screenshot 3: Source Selector Dialog ("Please select to use")
        if (showSourcePickerDialog) {
            StatusSourcePickerDialog(
                currentSource = uiState.selectedSource,
                permissionStateFor = uiState::permissionStateFor,
                onDismiss = { showSourcePickerDialog = false },
                onConfirmSource = { selected ->
                    viewModel.selectStatusSource(selected)
                    showSourcePickerDialog = false
                }
            )
        }

        // Top Bar Info Dialog
        if (showInfoDialog) {
            StatusSaverInfoDialog(
                selectedSource = uiState.selectedSource,
                onManageFolders = { showFolderManagerSheet = true },
                onViewDisclaimer = { showDisclaimerReviewDialog = true },
                onDismiss = { showInfoDialog = false }
            )
        }
    }
}

@Composable
private fun StatusSaverTopBar(
    selectedSource: WhatsAppSource,
    isScanning: Boolean,
    horizontalPadding: Dp,
    onBack: () -> Unit,
    onOpenSourcePicker: () -> Unit,
    onOpenInfo: () -> Unit,
    onRefresh: () -> Unit
) {
    val switcherDesc = stringResource(R.string.status_saver_source_switcher_desc)
    val isBusiness = selectedSource == WhatsAppSource.WHATSAPP_BUSINESS

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (horizontalPadding - 8.dp).coerceAtLeast(4.dp), end = (horizontalPadding - 8.dp).coerceAtLeast(4.dp), top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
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
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

        // Pill source switcher matching Screenshot 1/2/3 using app default MaterialTheme colors
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onOpenSourcePicker)
                .semantics {
                    role = Role.Button
                    contentDescription = switcherDesc
                }
                .padding(horizontal = 4.dp)
                .testTag("status_source_pill_button"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (!isBusiness) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    Color.Transparent
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = if (!isBusiness) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (isBusiness) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    Color.Transparent
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "B",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = if (isBusiness) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = stringResource(R.string.status_saver_title),
            fontFamily = OutfitFontFamily,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        IconButton(
            onClick = onOpenInfo,
            modifier = Modifier
                .size(48.dp)
                .testTag("status_saver_info_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = stringResource(R.string.status_saver_info_desc),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        IconButton(
            onClick = onRefresh,
            modifier = Modifier
                .size(48.dp)
                .testTag("status_saver_refresh_button")
        ) {
            if (isScanning) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.status_saver_refresh_desc),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun StatusMainTabRow(
    selectedTab: StatusMainTab,
    onSelectTab: (StatusMainTab) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val halfWidth = maxWidth / 2f
        val indicatorOffset by animateDpAsState(
            targetValue = if (selectedTab == StatusMainTab.RECENT) 0.dp else halfWidth,
            label = "status_tab_indicator_offset"
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth()) {
                val recentSelected = selectedTab == StatusMainTab.RECENT
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { onSelectTab(StatusMainTab.RECENT) }
                        .testTag("status_tab_recent"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.status_saver_tab_recent),
                        fontFamily = OutfitFontFamily,
                        fontSize = 15.sp,
                        fontWeight = if (recentSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (recentSelected) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                val savedSelected = selectedTab == StatusMainTab.SAVED
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { onSelectTab(StatusMainTab.SAVED) }
                        .testTag("status_tab_saved"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.status_saver_tab_saved),
                        fontFamily = OutfitFontFamily,
                        fontSize = 15.sp,
                        fontWeight = if (savedSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (savedSelected) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(halfWidth)
                        .height(2.5.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}
