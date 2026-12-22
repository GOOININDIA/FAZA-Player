package com.example.qr.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.qr.model.QrContentType
import com.example.qr.model.QrHistoryItem
import com.example.qr.viewmodel.QrUiState
import com.example.qr.viewmodel.QrViewModel
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun FazaQrScreen(
    viewModel: QrViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraPermissionDenied by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        cameraPermissionDenied = !granted
        if (granted) {
            viewModel.startCameraScanning()
        } else {
            viewModel.stopCameraScanning()
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.scanGalleryImage(uri)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearStatusMessage()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopCameraScanning()
        }
    }

    if (uiState.showGenerator) {
        FazaQrGeneratorSheet(
            state = uiState.generator,
            onUpdateState = viewModel::updateGenerator,
            onGenerate = viewModel::generateCode,
            onSaveToGallery = viewModel::saveGeneratedToGallery,
            onShareImage = {
                viewModel.prepareShareGeneratedImage { uri ->
                    shareQrImageUri(context, uri)
                }
            },
            onBack = { viewModel.setShowGenerator(false) }
        )
        return
    }

    BackHandler {
        viewModel.stopCameraScanning()
        onBack()
    }

    fun handleScanQrClick() {
        if (uiState.isCameraScanning) {
            viewModel.stopCameraScanning()
            return
        }
        val grantedNow = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasCameraPermission = grantedNow
        if (grantedNow) {
            cameraPermissionDenied = false
            viewModel.startCameraScanning()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("faza_qr_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        ExpressiveAmbientHeaderBackdrop(
            tone = BentoTone.ICE_CYAN,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
        ) {
            FreshSubScreenHeader(
                title = stringResource(R.string.qr_screen_title),
                subtitle = stringResource(R.string.qr_screen_subtitle),
                onBack = {
                    viewModel.stopCameraScanning()
                    onBack()
                },
                backTestTag = "qr_back_button"
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding,
                    top = 8.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "qr_scanner_stage") {
                    QrScannerViewportCard(
                        uiState = uiState,
                        hasCameraPermission = hasCameraPermission,
                        cameraPermissionDenied = cameraPermissionDenied,
                        onAnalyzeFrame = viewModel::analyzeCameraFrame,
                        onCapabilitiesReady = viewModel::updateCameraCapabilities,
                        onToggleFlash = viewModel::toggleFlash,
                        onSwitchCamera = viewModel::switchCamera,
                        onSetZoomRatio = viewModel::setZoomRatio,
                        onStartScan = ::handleScanQrClick,
                        onOpenAppSettings = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                )
                            }
                        }
                    )
                }

                item(key = "qr_primary_actions") {
                    QrPrimaryActionStrip(
                        isScanning = uiState.isCameraScanning,
                        isScanningGallery = uiState.isScanningGallery,
                        onScanQr = ::handleScanQrClick,
                        onOpenGenerator = { viewModel.setShowGenerator(true) },
                        onScanFromGallery = {
                            runCatching {
                                galleryPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }.onFailure {
                                Toast.makeText(context, "Unable to open photo picker", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }

                item(key = "qr_history_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.qr_recent_history_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onBackground
                            )
                            if (historyItems.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = cs.primaryContainer
                                ) {
                                    Text(
                                        text = "${historyItems.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        if (historyItems.isNotEmpty()) {
                            TextButton(
                                onClick = { showClearHistoryConfirm = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("qr_clear_history_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.qr_clear_all_action))
                            }
                        }
                    }
                }

                if (historyItems.isEmpty()) {
                    item(key = "qr_history_empty") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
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
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = stringResource(R.string.qr_history_empty_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.qr_history_empty_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(historyItems, key = { it.id }) { item ->
                        QrHistoryCard(
                            item = item,
                            onClick = { viewModel.openHistoryItem(item) },
                            onDelete = { viewModel.deleteHistoryItem(item.id) }
                        )
                    }
                }
            }
        }
    }

    val activeResult = uiState.activeResult
    if (activeResult != null) {
        FazaQrResultDialog(
            result = activeResult,
            onDismiss = viewModel::dismissActiveResult,
            onScanAgain = viewModel::resetSessionAndKeepScanning
        )
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text(stringResource(R.string.qr_clear_history_dialog_title)) },
            text = { Text(stringResource(R.string.qr_clear_history_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearHistoryConfirm = false
                        viewModel.clearAllHistory()
                    },
                    modifier = Modifier.testTag("qr_confirm_clear_history_button")
                ) {
                    Text(stringResource(R.string.qr_clear_all_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) {
                    Text(stringResource(R.string.qr_action_cancel))
                }
            }
        )
    }
}

@Composable
private fun QrScannerViewportCard(
    uiState: QrUiState,
    hasCameraPermission: Boolean,
    cameraPermissionDenied: Boolean,
    onAnalyzeFrame: (androidx.camera.core.ImageProxy, () -> Unit) -> Unit,
    onCapabilitiesReady: (hasFlash: Boolean, minZoom: Float, maxZoom: Float) -> Unit,
    onToggleFlash: () -> Unit,
    onSwitchCamera: () -> Unit,
    onSetZoomRatio: (Float) -> Unit,
    onStartScan: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isLiveActive = uiState.isCameraScanning && hasCameraPermission

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, cs.primary.copy(alpha = if (isLiveActive) 0.55f else 0.25f)),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qr_scanner_viewport_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(Color(0xFF0A0D12))
                    .pointerInput(isLiveActive, uiState.zoomRatio) {
                        if (!isLiveActive) return@pointerInput
                        detectTransformGestures { _, _, zoomChange, _ ->
                            if (zoomChange != 1f) {
                                onSetZoomRatio(uiState.zoomRatio * zoomChange)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isLiveActive) {
                    QrCameraPreview(
                        useFrontCamera = uiState.useFrontCamera,
                        isFlashOn = uiState.isFlashOn,
                        zoomRatio = uiState.zoomRatio,
                        onAnalyzeFrame = onAnalyzeFrame,
                        onCapabilitiesReady = onCapabilitiesReady,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer.copy(alpha = 0.22f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CenterFocusStrong,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text(
                            text = if (cameraPermissionDenied) {
                                stringResource(R.string.qr_camera_permission_needed_title)
                            } else {
                                stringResource(R.string.qr_scanner_idle_title)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (cameraPermissionDenied) {
                                stringResource(R.string.qr_camera_permission_needed_desc)
                            } else {
                                stringResource(R.string.qr_scanner_idle_subtitle)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.74f),
                            textAlign = TextAlign.Center
                        )
                        if (cameraPermissionDenied) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onStartScan,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(stringResource(R.string.qr_retry_permission))
                                }
                                Button(
                                    onClick = onOpenAppSettings,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(stringResource(R.string.qr_open_settings))
                                }
                            }
                        }
                    }
                }

                // Animated laser scanning line + viewfinder corner brackets
                QrAnimatedScanOverlay(
                    isLiveActive = isLiveActive,
                    accentColor = cs.primary,
                    modifier = Modifier.fillMaxSize()
                )

                // Top-left live/offline status chip
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (isLiveActive) {
                            stringResource(R.string.qr_badge_live_scanning)
                        } else {
                            stringResource(R.string.qr_badge_offline_ready)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Top-right camera controls: Flash + Switch Camera
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.62f)
                    ) {
                        IconButton(
                            onClick = onToggleFlash,
                            enabled = isLiveActive && uiState.hasFlashUnit && !uiState.useFrontCamera,
                            modifier = Modifier.testTag("qr_flash_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.isFlashOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = stringResource(R.string.qr_flash_toggle_desc),
                                tint = if (uiState.isFlashOn) cs.primary else Color.White
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.62f)
                    ) {
                        IconButton(
                            onClick = onSwitchCamera,
                            modifier = Modifier.testTag("qr_switch_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = stringResource(R.string.qr_switch_camera_desc),
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Zoom control strip when camera scanning is active
            AnimatedVisibility(visible = isLiveActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cs.surfaceContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { onSetZoomRatio(uiState.zoomRatio - 0.5f) },
                        enabled = uiState.zoomRatio > uiState.minZoomRatio,
                        modifier = Modifier.testTag("qr_zoom_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = stringResource(R.string.qr_zoom_out_desc)
                        )
                    }

                    Slider(
                        value = uiState.zoomRatio.coerceIn(uiState.minZoomRatio, uiState.maxZoomRatio),
                        onValueChange = onSetZoomRatio,
                        valueRange = uiState.minZoomRatio..uiState.maxZoomRatio.coerceAtLeast(uiState.minZoomRatio + 0.1f),
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = { onSetZoomRatio(uiState.zoomRatio + 0.5f) },
                        enabled = uiState.zoomRatio < uiState.maxZoomRatio,
                        modifier = Modifier.testTag("qr_zoom_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = stringResource(R.string.qr_zoom_in_desc)
                        )
                    }

                    Text(
                        text = String.format(java.util.Locale.US, "%.1fx", uiState.zoomRatio),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = cs.primary,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QrAnimatedScanOverlay(
    isLiveActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "qr_scan_line")
    val lineProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "qr_scan_line_progress"
    )

    Canvas(modifier = modifier) {
        val frameW = size.width * 0.68f
        val frameH = size.height * 0.68f
        val left = (size.width - frameW) / 2f
        val top = (size.height - frameH) / 2f
        val right = left + frameW
        val bottom = top + frameH
        val cornerLen = (frameW.coerceAtMost(frameH)) * 0.16f
        val strokePx = 3.5.dp.toPx()
        val bracketColor = if (isLiveActive) accentColor else accentColor.copy(alpha = 0.7f)

        // Top-left bracket
        drawLine(bracketColor, Offset(left, top + cornerLen), Offset(left, top), strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(left, top), Offset(left + cornerLen, top), strokeWidth = strokePx, cap = StrokeCap.Round)
        // Top-right bracket
        drawLine(bracketColor, Offset(right - cornerLen, top), Offset(right, top), strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(right, top), Offset(right, top + cornerLen), strokeWidth = strokePx, cap = StrokeCap.Round)
        // Bottom-left bracket
        drawLine(bracketColor, Offset(left, bottom - cornerLen), Offset(left, bottom), strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(left, bottom), Offset(left + cornerLen, bottom), strokeWidth = strokePx, cap = StrokeCap.Round)
        // Bottom-right bracket
        drawLine(bracketColor, Offset(right - cornerLen, bottom), Offset(right, bottom), strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(right, bottom - cornerLen), Offset(right, bottom), strokeWidth = strokePx, cap = StrokeCap.Round)

        // Animated laser scanning line inside frame
        val y = top + 12f + (frameH - 24f) * lineProgress
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    accentColor.copy(alpha = 0.95f),
                    Color.White.copy(alpha = 0.95f),
                    accentColor.copy(alpha = 0.95f),
                    Color.Transparent
                ),
                startX = left + 10f,
                endX = right - 10f
            ),
            start = Offset(left + 10f, y),
            end = Offset(right - 10f, y),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun QrCameraPreview(
    useFrontCamera: Boolean,
    isFlashOn: Boolean,
    zoomRatio: Float,
    onAnalyzeFrame: (androidx.camera.core.ImageProxy, () -> Unit) -> Unit,
    onCapabilitiesReady: (hasFlash: Boolean, minZoom: Float, maxZoom: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
            analysisExecutor.shutdown()
        }
    }

    LaunchedEffect(useFrontCamera) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                runCatching {
                    val provider = providerFuture.get()
                    val selector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    val isBusy = AtomicBoolean(false)
                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        if (isBusy.compareAndSet(false, true)) {
                            onAnalyzeFrame(imageProxy) {
                                isBusy.set(false)
                            }
                        } else {
                            imageProxy.close()
                        }
                    }

                    provider.unbindAll()
                    val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                    boundCamera = cam
                    val zoomState = cam.cameraInfo.zoomState.value
                    onCapabilitiesReady(
                        cam.cameraInfo.hasFlashUnit(),
                        zoomState?.minZoomRatio ?: 1f,
                        zoomState?.maxZoomRatio ?: 4f
                    )
                }.onFailure { err ->
                    Log.e("FazaQrCamera", "Failed to bind CameraX", err)
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    LaunchedEffect(boundCamera, isFlashOn, useFrontCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit() && !useFrontCamera) {
            runCatching { cam.cameraControl.enableTorch(isFlashOn) }
        }
    }

    LaunchedEffect(boundCamera, zoomRatio) {
        val cam = boundCamera ?: return@LaunchedEffect
        runCatching { cam.cameraControl.setZoomRatio(zoomRatio) }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

@Composable
private fun QrPrimaryActionStrip(
    isScanning: Boolean,
    isScanningGallery: Boolean,
    onScanQr: () -> Unit,
    onOpenGenerator: () -> Unit,
    onScanFromGallery: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onScanQr,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("qr_scan_button")
        ) {
            Icon(
                imageVector = if (isScanning) Icons.Rounded.StopCircle else Icons.Rounded.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isScanning) {
                    stringResource(R.string.qr_stop_scan_button)
                } else {
                    stringResource(R.string.qr_scan_qr_button)
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onOpenGenerator,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("qr_generate_button")
            ) {
                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.qr_generate_qr_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = onScanFromGallery,
                enabled = !isScanningGallery,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("qr_gallery_button")
            ) {
                if (isScanningGallery) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.qr_scan_gallery_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QrHistoryCard(
    item: QrHistoryItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val dateLabel = remember(item.scannedAtMs) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(item.scannedAtMs))
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qr_history_item_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconForContentType(item.contentType),
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cs.secondaryContainer
                    ) {
                        Text(
                            text = item.format.shortBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = item.contentType.displayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary
                    )
                }

                Text(
                    text = item.displayValue,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = cs.onSurface
                )

                Text(
                    text = "${item.source.label} • $dateLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("qr_delete_history_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.qr_delete_entry_desc),
                    tint = cs.error
                )
            }
        }
    }
}

private fun iconForContentType(type: QrContentType): ImageVector = when (type) {
    QrContentType.URL -> Icons.Rounded.Language
    QrContentType.WIFI -> Icons.Rounded.Wifi
    QrContentType.CONTACT -> Icons.Rounded.Person
    QrContentType.PHONE -> Icons.Rounded.Phone
    QrContentType.EMAIL -> Icons.Rounded.Email
    QrContentType.SMS -> Icons.Rounded.Sms
    QrContentType.LOCATION -> Icons.Rounded.LocationOn
    QrContentType.PRODUCT -> Icons.Rounded.QrCodeScanner
    QrContentType.TEXT -> Icons.Rounded.TextFields
}
