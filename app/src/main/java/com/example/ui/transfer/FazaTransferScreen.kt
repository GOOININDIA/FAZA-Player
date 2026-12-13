package com.example.ui.transfer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.VideoFolder
import com.example.photos.PhotoAlbum
import com.example.transfer.DiscoveredTransferPeer
import com.example.transfer.FazaTransferViewModel
import com.example.transfer.TransferCategory
import com.example.transfer.TransferDirection
import com.example.transfer.TransferNetworkUtils
import com.example.transfer.TransferProgressItem
import com.example.transfer.TransferQueueItem
import com.example.transfer.TransferServerState
import com.example.transfer.TransferStatus
import com.example.ui.components.formatFileSize
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily

private enum class TransferTab(val label: String, val icon: ImageVector) {
    SEND("Send", Icons.Rounded.Upload),
    RECEIVE("Receive", Icons.Rounded.Download),
    ACTIVITY("Activity", Icons.Rounded.History)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FazaTransferScreen(
    viewModel: FazaTransferViewModel,
    videoFolders: List<VideoFolder>,
    photoAlbums: List<PhotoAlbum>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val serverState by viewModel.serverState.collectAsStateWithLifecycle()
    val sendQueue by viewModel.sendQueue.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val discoveredPeers by viewModel.discoveredPeers.collectAsStateWithLifecycle()
    val isScanningPeers by viewModel.isScanningPeers.collectAsStateWithLifecycle()
    val connectedPeer by viewModel.connectedPeer.collectAsStateWithLifecycle()
    val connectedPeerItems by viewModel.connectedPeerItems.collectAsStateWithLifecycle()
    val isConnectingPeer by viewModel.isConnectingPeer.collectAsStateWithLifecycle()
    val peerConnectionError by viewModel.peerConnectionError.collectAsStateWithLifecycle()
    val transferHistory by viewModel.transferHistory.collectAsStateWithLifecycle()
    val statusToast by viewModel.statusToast.collectAsStateWithLifecycle()

    var activeTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val activeTab = TransferTab.entries[activeTabIndex.coerceIn(0, TransferTab.entries.lastIndex)]

    var showVideoPicker by remember { mutableStateOf(false) }
    var showPhotoPicker by remember { mutableStateOf(false) }
    var showAppsPicker by remember { mutableStateOf(false) }

    var manualHost by rememberSaveable { mutableStateOf("") }
    var manualPort by rememberSaveable { mutableStateOf(TransferNetworkUtils.DEFAULT_PORT.toString()) }
    var manualPin by rememberSaveable { mutableStateOf("") }

    val allVideos = remember(videoFolders) { videoFolders.flatMap { it.videos }.distinctBy { it.id } }
    val allPhotos = remember(photoAlbums) { photoAlbums.flatMap { it.photos }.distinctBy { it.id } }

    LaunchedEffect(statusToast) {
        val msg = statusToast
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearStatusToast()
        }
    }

    // Automatically scan for nearby offline FAZA TRANSFER servers when on Receive tab
    DisposableEffect(activeTab) {
        if (activeTab == TransferTab.RECEIVE) {
            viewModel.startPeerScanning()
        } else {
            viewModel.stopPeerScanning()
        }
        onDispose {
            if (activeTab == TransferTab.RECEIVE) {
                viewModel.stopPeerScanning()
            }
        }
    }

    val systemVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addDocumentUrisToQueue(uris, TransferCategory.VIDEO)
    }

    val systemPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addDocumentUrisToQueue(uris, TransferCategory.PHOTO)
    }

    val systemAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addDocumentUrisToQueue(uris, TransferCategory.AUDIO)
    }

    val systemAnyFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addDocumentUrisToQueue(uris, forcedCategory = null)
    }

    val activeTransferCount = transferHistory.count { it.status == TransferStatus.TRANSFERRING }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("faza_transfer_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.faza_transfer_title),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.faza_transfer_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Live Server Status Pill
            val liveGreen = Color(0xFF22C55E)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (serverState.isRunning) liveGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (serverState.isRunning) liveGreen.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (serverState.isRunning) liveGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Text(
                        text = if (serverState.isRunning) "LIVE" else "OFFLINE",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (serverState.isRunning) liveGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Segmented Mode Bar (Send | Receive | Activity)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TransferTab.entries.forEachIndexed { idx, tab ->
                    val selected = activeTab == tab
                    val badge = when (tab) {
                        TransferTab.SEND -> sendQueue.size.takeIf { it > 0 }?.toString()
                        TransferTab.RECEIVE -> discoveredPeers.size.takeIf { it > 0 }?.toString()
                        TransferTab.ACTIVITY -> (activeTransferCount.takeIf { it > 0 } ?: transferHistory.size.takeIf { it > 0 })?.toString()
                    }
                    Surface(
                        onClick = { activeTabIndex = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("faza_transfer_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = tab.label,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (badge != null) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    }
                                ) {
                                    Text(
                                        text = badge,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when (activeTab) {
            TransferTab.SEND -> SendTabContent(
                serverState = serverState,
                sendQueue = sendQueue,
                onStartServer = { viewModel.startServer() },
                onStopServer = viewModel::stopServer,
                onRefreshIp = viewModel::refreshLocalIp,
                onCopyShareUrl = { url -> copyToClipboard(context, "FAZA Transfer Link", url) },
                onPickVideos = {
                    if (allVideos.isNotEmpty()) showVideoPicker = true
                    else runCatching { systemVideoPicker.launch(arrayOf("video/*")) }
                },
                onPickPhotos = {
                    if (allPhotos.isNotEmpty()) showPhotoPicker = true
                    else runCatching {
                        systemPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                },
                onPickApps = {
                    viewModel.loadInstalledApps()
                    showAppsPicker = true
                },
                onPickAudio = { runCatching { systemAudioPicker.launch(arrayOf("audio/*")) } },
                onPickAnyFiles = { runCatching { systemAnyFilePicker.launch(arrayOf("*/*")) } },
                onRemoveQueueItem = viewModel::removeQueueItem,
                onClearQueue = viewModel::clearSendQueue
            )

            TransferTab.RECEIVE -> ReceiveTabContent(
                serverState = serverState,
                discoveredPeers = discoveredPeers,
                isScanningPeers = isScanningPeers,
                connectedPeer = connectedPeer,
                connectedPeerItems = connectedPeerItems,
                isConnectingPeer = isConnectingPeer,
                connectionError = peerConnectionError,
                manualHost = manualHost,
                manualPort = manualPort,
                manualPin = manualPin,
                sendQueueCount = sendQueue.size,
                onManualHostChange = { manualHost = it },
                onManualPortChange = { manualPort = it.filter { ch -> ch.isDigit() }.take(5) },
                onManualPinChange = { manualPin = it.filter { ch -> ch.isDigit() }.take(4) },
                onConnectPeer = { host, port, pin -> viewModel.connectToPeer(host, port, pin) },
                onDisconnectPeer = viewModel::disconnectPeer,
                onDownloadItem = viewModel::downloadPeerItem,
                onDownloadAll = viewModel::downloadAllFromPeer,
                onPushMyQueue = viewModel::pushQueueToConnectedPeer,
                onStartReceiverServer = {
                    if (!serverState.isRunning) viewModel.startServer()
                },
                onCopyShareUrl = { url -> copyToClipboard(context, "FAZA Transfer Link", url) }
            )

            TransferTab.ACTIVITY -> ActivityTabContent(
                history = transferHistory,
                onClearCompleted = viewModel::clearCompletedHistory
            )
        }
    }

    if (showVideoPicker) {
        TransferVideoPickerSheet(
            videos = allVideos,
            onConfirm = viewModel::addVideosToQueue,
            onBrowseSystem = { runCatching { systemVideoPicker.launch(arrayOf("video/*")) } },
            onDismiss = { showVideoPicker = false }
        )
    }

    if (showPhotoPicker) {
        TransferPhotoPickerSheet(
            photos = allPhotos,
            onConfirm = viewModel::addPhotosToQueue,
            onBrowseSystemPhotos = {
                runCatching {
                    systemPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            },
            onDismiss = { showPhotoPicker = false }
        )
    }

    if (showAppsPicker) {
        TransferAppsPickerSheet(
            apps = installedApps,
            isLoading = isLoadingApps,
            onConfirm = viewModel::addAppsToQueue,
            onBrowseApkFile = {
                runCatching {
                    systemAnyFilePicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                }
            },
            onDismiss = { showAppsPicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SendTabContent(
    serverState: TransferServerState,
    sendQueue: List<TransferQueueItem>,
    onStartServer: () -> Unit,
    onStopServer: () -> Unit,
    onRefreshIp: () -> Unit,
    onCopyShareUrl: (String) -> Unit,
    onPickVideos: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickApps: () -> Unit,
    onPickAudio: () -> Unit,
    onPickAnyFiles: () -> Unit,
    onRemoveQueueItem: (String) -> Unit,
    onClearQueue: () -> Unit
) {
    val totalQueueSize = remember(sendQueue) { sendQueue.sumOf { it.sizeBytes.coerceAtLeast(0L) } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Fast Local Server Hero Card
        item(key = "fast_server_hero") {
            FastServerHeroCard(
                serverState = serverState,
                queueCount = sendQueue.size,
                totalQueueSize = totalQueueSize,
                onStartServer = onStartServer,
                onStopServer = onStopServer,
                onRefreshIp = onRefreshIp,
                onCopyShareUrl = onCopyShareUrl
            )
        }

        // Category Quick Pickers
        item(key = "category_pickers") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ADD FILES TO TRANSFER",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.8.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CategoryPickChip(
                        label = "Videos",
                        icon = Icons.Rounded.VideoFile,
                        accent = transferCategoryColor(TransferCategory.VIDEO),
                        onClick = onPickVideos,
                        testTag = "faza_transfer_add_videos"
                    )
                    CategoryPickChip(
                        label = "Photos",
                        icon = Icons.Rounded.Photo,
                        accent = transferCategoryColor(TransferCategory.PHOTO),
                        onClick = onPickPhotos,
                        testTag = "faza_transfer_add_photos"
                    )
                    CategoryPickChip(
                        label = "Apps (APK)",
                        icon = Icons.Rounded.Android,
                        accent = transferCategoryColor(TransferCategory.APP),
                        onClick = onPickApps,
                        testTag = "faza_transfer_add_apps"
                    )
                    CategoryPickChip(
                        label = "Audio",
                        icon = Icons.Rounded.AudioFile,
                        accent = transferCategoryColor(TransferCategory.AUDIO),
                        onClick = onPickAudio,
                        testTag = "faza_transfer_add_audio"
                    )
                    CategoryPickChip(
                        label = "All Files",
                        icon = Icons.Rounded.InsertDriveFile,
                        accent = transferCategoryColor(TransferCategory.FILE),
                        onClick = onPickAnyFiles,
                        testTag = "faza_transfer_add_files"
                    )
                }
            }
        }

        // Queue Header
        item(key = "queue_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Transfer Queue (${sendQueue.size})",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (sendQueue.isNotEmpty()) {
                        Text(
                            text = "Total ${formatFileSize(totalQueueSize)} ready for instant offline transfer",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (sendQueue.isNotEmpty()) {
                    TextButton(
                        onClick = onClearQueue,
                        modifier = Modifier.testTag("faza_transfer_clear_queue")
                    ) {
                        Text("Clear All")
                    }
                }
            }
        }

        if (sendQueue.isEmpty()) {
            item(key = "queue_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Zero-Internet High-Speed LAN Sharing",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Pick videos, photos, installed apps (APKs), music, or any file above, then tap Start Fast Server. Works over Wi-Fi or Mobile Hotspot with FAZA Player or any browser.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(sendQueue, key = { it.id }) { item ->
                QueueItemCard(
                    item = item,
                    trailingAction = {
                        IconButton(onClick = { onRemoveQueueItem(item.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove ${item.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FastServerHeroCard(
    serverState: TransferServerState,
    queueCount: Int,
    totalQueueSize: Long,
    onStartServer: () -> Unit,
    onStopServer: () -> Unit,
    onRefreshIp: () -> Unit,
    onCopyShareUrl: (String) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val liveGreen = Color(0xFF22C55E)
    val bgBrush = if (serverState.isRunning) {
        Brush.linearGradient(
            listOf(
                liveGreen.copy(alpha = 0.16f),
                accent.copy(alpha = 0.12f),
                MaterialTheme.colorScheme.surfaceContainerHigh
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                accent.copy(alpha = 0.16f),
                MaterialTheme.colorScheme.surfaceContainerHigh
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            if (serverState.isRunning) liveGreen.copy(alpha = 0.5f) else accent.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(bgBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (serverState.isRunning) liveGreen.copy(alpha = 0.2f) else accent.copy(alpha = 0.2f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiTethering,
                        contentDescription = null,
                        tint = if (serverState.isRunning) liveGreen else accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (serverState.isRunning) "Fast LAN Server Running" else "Offline High-Speed Server",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (serverState.isRunning) {
                            "${serverState.activeConnections} active • ${TransferNetworkUtils.formatSpeed(serverState.currentSpeedBytesPerSec)} • ${formatFileSize(serverState.totalBytesServed)} served"
                        } else {
                            "256 KB streaming engine • $queueCount file(s) (${formatFileSize(totalQueueSize)})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = serverState.isRunning) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LOCAL SERVER ADDRESS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = serverState.shareUrl,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "PIN",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = serverState.pin,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onCopyShareUrl(serverState.quickPinUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("faza_transfer_copy_link")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Link", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRefreshIp,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("faza_transfer_refresh_ip")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh local IP", modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(
                        text = "Tip: Connect both devices to the same Wi-Fi or Mobile Hotspot. Open the link in any phone/PC browser or tap Receive in FAZA Player.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            serverState.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = if (serverState.isRunning) onStopServer else onStartServer,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (serverState.isRunning) MaterialTheme.colorScheme.error else accent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("faza_transfer_server_toggle")
            ) {
                Icon(
                    imageVector = if (serverState.isRunning) Icons.Rounded.PowerSettingsNew else Icons.Rounded.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (serverState.isRunning) "Stop Local Server" else "Start Fast Offline Server",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CategoryPickChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        modifier = Modifier
            .height(44.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ReceiveTabContent(
    serverState: TransferServerState,
    discoveredPeers: List<DiscoveredTransferPeer>,
    isScanningPeers: Boolean,
    connectedPeer: DiscoveredTransferPeer?,
    connectedPeerItems: List<TransferQueueItem>,
    isConnectingPeer: Boolean,
    connectionError: String?,
    manualHost: String,
    manualPort: String,
    manualPin: String,
    sendQueueCount: Int,
    onManualHostChange: (String) -> Unit,
    onManualPortChange: (String) -> Unit,
    onManualPinChange: (String) -> Unit,
    onConnectPeer: (String, Int, String) -> Unit,
    onDisconnectPeer: () -> Unit,
    onDownloadItem: (TransferQueueItem) -> Unit,
    onDownloadAll: () -> Unit,
    onPushMyQueue: () -> Unit,
    onStartReceiverServer: () -> Unit,
    onCopyShareUrl: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (connectedPeer != null) {
            item(key = "connected_peer_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Connected to ${connectedPeer.deviceName}",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${connectedPeer.host}:${connectedPeer.port} • ${connectedPeerItems.size} file(s)",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = onDisconnectPeer) {
                                Text("Disconnect")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onDownloadAll,
                                enabled = connectedPeerItems.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("faza_transfer_receive_all_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Receive All", maxLines = 1)
                            }
                            if (sendQueueCount > 0) {
                                OutlinedButton(
                                    onClick = onPushMyQueue,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Push ($sendQueueCount)", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            if (connectedPeerItems.isEmpty()) {
                item(key = "peer_no_items") {
                    Text(
                        text = "No files queued on ${connectedPeer.deviceName} yet. Ask the sender to add videos, photos, apps, or files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            } else {
                items(connectedPeerItems, key = { it.id }) { item ->
                    QueueItemCard(
                        item = item,
                        trailingAction = {
                            Button(
                                onClick = { onDownloadItem(item) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = "Download ${item.name}", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Get", fontSize = 12.sp)
                            }
                        }
                    )
                }
            }
        } else {
            // Live Offline Radar Discovery Card
            item(key = "nearby_radar_card") {
                NearbyRadarCard(
                    isScanning = isScanningPeers,
                    peers = discoveredPeers,
                    onTapPeer = { peer ->
                        onConnectPeer(peer.host, peer.port, peer.pin)
                    }
                )
            }

            // Manual Direct LAN IP + PIN Connect Card
            item(key = "manual_connect_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Direct Fast IP Connect",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        OutlinedTextField(
                            value = manualHost,
                            onValueChange = onManualHostChange,
                            singleLine = true,
                            label = { Text("Sender LAN IP (e.g. 192.168.1.12)") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("faza_transfer_ip_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = manualPort,
                                onValueChange = onManualPortChange,
                                singleLine = true,
                                label = { Text("Port") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = manualPin,
                                onValueChange = onManualPinChange,
                                singleLine = true,
                                label = { Text("4-Digit PIN") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("faza_transfer_pin_input")
                            )
                        }
                        if (!connectionError.isNullOrBlank()) {
                            Text(
                                text = connectionError,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = {
                                val portInt = manualPort.toIntOrNull() ?: TransferNetworkUtils.DEFAULT_PORT
                                onConnectPeer(manualHost, portInt, manualPin)
                            },
                            enabled = !isConnectingPeer && manualHost.isNotBlank() && manualPin.length == 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("faza_transfer_connect_button")
                        ) {
                            if (isConnectingPeer) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Connect to Sender", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Receive directly from PC / iPhone Browser Card
            item(key = "receive_from_browser_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Receive from PC / iPhone / Any Browser",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = if (serverState.isRunning) {
                                "Open ${serverState.shareUrl} (PIN: ${serverState.pin}) on any device on the same Wi-Fi or Hotspot to upload files straight into Downloads/FAZA Transfer."
                            } else {
                                "Start your local server to accept high-speed uploads from any laptop, Mac, iPhone, or Android browser offline."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (serverState.isRunning) {
                            OutlinedButton(
                                onClick = { onCopyShareUrl(serverState.quickPinUrl) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Upload Link")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onStartReceiverServer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.WifiTethering, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Enable Browser Receive")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NearbyRadarCard(
    isScanning: Boolean,
    peers: List<DiscoveredTransferPeer>,
    onTapPeer: (DiscoveredTransferPeer) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val pulseTransition = rememberInfiniteTransition(label = "radarPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarWave"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isScanning) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r1 = size.minDimension * 0.5f * pulse
                            val r2 = size.minDimension * 0.5f * ((pulse + 0.5f) % 1f)
                            drawCircle(
                                color = accent.copy(alpha = (1f - pulse) * 0.55f),
                                radius = r1,
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawCircle(
                                color = accent.copy(alpha = (1f - ((pulse + 0.5f) % 1f)) * 0.55f),
                                radius = r2,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nearby Offline FAZA Servers",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (peers.isEmpty()) {
                            "Scanning same Wi-Fi / Mobile Hotspot automatically..."
                        } else {
                            "${peers.size} device(s) found — tap to connect fast"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            peers.forEach { peer ->
                Surface(
                    onClick = { onTapPeer(peer) },
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = peer.deviceName,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${peer.host}:${peer.port} • ${peer.fileCount} file(s) (${formatFileSize(peer.totalBytes)})",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent
                        ) {
                            Text(
                                text = "Connect",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityTabContent(
    history: List<TransferProgressItem>,
    onClearCompleted: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (history.isEmpty()) {
            item(key = "activity_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No Transfers Yet",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Live speeds (MB/s), progress bars, and files saved to Downloads/FAZA Transfer will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item(key = "activity_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Transfers (${history.size})",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onClearCompleted) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear Done")
                    }
                }
            }

            items(history, key = { it.id }) { item ->
                TransferActivityCard(item = item)
            }
        }
    }
}

@Composable
private fun QueueItemCard(
    item: TransferQueueItem,
    trailingAction: @Composable () -> Unit
) {
    val accent = transferCategoryColor(item.category)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = transferCategoryIcon(item.category),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.category.label} • ${formatFileSize(item.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            trailingAction()
        }
    }
}

@Composable
private fun TransferActivityCard(item: TransferProgressItem) {
    val accent = when (item.status) {
        TransferStatus.COMPLETED -> Color(0xFF22C55E)
        TransferStatus.FAILED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = when (item.status) {
                        TransferStatus.COMPLETED -> Icons.Rounded.CheckCircle
                        TransferStatus.FAILED -> Icons.Rounded.ErrorOutline
                        else -> if (item.direction == TransferDirection.SEND) Icons.Rounded.Upload else Icons.Rounded.Download
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val dirLabel = if (item.direction == TransferDirection.SEND) "Sent" else "Received"
                    Text(
                        text = "$dirLabel • ${formatFileSize(item.bytesTransferred)} / ${formatFileSize(item.totalBytes)}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.speedBytesPerSec > 0L) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = TransferNetworkUtils.formatSpeed(item.speedBytesPerSec),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (item.status == TransferStatus.TRANSFERRING) {
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                )
            }

            if (item.status == TransferStatus.COMPLETED && !item.savedLocationLabel.isNullOrBlank()) {
                Text(
                    text = "Saved to ${item.savedLocationLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }

            if (item.status == TransferStatus.FAILED && !item.errorMessage.isNullOrBlank()) {
                Text(
                    text = item.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "Copied: $text", Toast.LENGTH_SHORT).show()
}
