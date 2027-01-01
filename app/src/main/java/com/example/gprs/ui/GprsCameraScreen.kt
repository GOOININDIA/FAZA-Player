package com.example.gprs.ui

import android.graphics.Bitmap
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.gprs.model.GprsCameraFacing
import com.example.gprs.model.GprsFlashMode
import com.example.gprs.model.GprsOverlayPosition
import com.example.gprs.model.GprsUiState
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun GprsCameraScreen(
    state: GprsUiState,
    miniMapBitmap: Bitmap?,
    onBack: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenGallery: () -> Unit,
    onImportPhoto: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshLocation: () -> Unit,
    onSwitchCamera: () -> Unit,
    onCycleFlash: () -> Unit,
    onCycleCaptureRotation: () -> Unit = {},
    onZoomChange: (Float, Float) -> Unit,
    onCreateCaptureFile: () -> File,
    onShutterSound: () -> Unit,
    onPhotoCaptured: (File) -> Unit,
    onCaptureError: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var focusIndicator by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(focusIndicator) {
        if (focusIndicator != null) {
            delay(1100)
            focusIndicator = null
        }
    }

    LaunchedEffect(state.flashMode, imageCapture) {
        imageCapture?.flashMode = when (state.flashMode) {
            GprsFlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
            GprsFlashMode.ON -> ImageCapture.FLASH_MODE_ON
            GprsFlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
        }
    }

    LaunchedEffect(state.zoomRatio, activeCamera) {
        activeCamera?.cameraControl?.setZoomRatio(state.zoomRatio)
    }

    val effectiveTemplate = state.effectiveTemplate

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surfaceContainerLowest)
    ) {
        if (state.hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(activeCamera, previewViewRef) {
                        detectTapGestures { offset ->
                            focusIndicator = offset
                            val pv = previewViewRef ?: return@detectTapGestures
                            val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(point)
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            activeCamera?.cameraControl?.startFocusAndMetering(action)
                        }
                    }
                    .pointerInput(activeCamera, state.maxZoomRatio, state.zoomRatio) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) {
                                val nextZoom = (state.zoomRatio * zoom).coerceIn(1f, state.maxZoomRatio)
                                onZoomChange(nextZoom, state.maxZoomRatio)
                            }
                        }
                    }
            ) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            previewViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                DisposableEffect(state.cameraFacing, lifecycleOwner) {
                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    var cameraProvider: ProcessCameraProvider? = null
                    val executor = ContextCompat.getMainExecutor(context)
                    providerFuture.addListener({
                        runCatching {
                            val provider = providerFuture.get()
                            cameraProvider = provider
                            val preview = Preview.Builder().build().also { p ->
                                previewViewRef?.surfaceProvider?.let(p::setSurfaceProvider)
                            }
                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .setFlashMode(
                                    when (state.flashMode) {
                                        GprsFlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                                        GprsFlashMode.ON -> ImageCapture.FLASH_MODE_ON
                                        GprsFlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
                                    }
                                )
                                .build()
                            val selector = if (state.cameraFacing == GprsCameraFacing.FRONT) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            provider.unbindAll()
                            val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                            imageCapture = capture
                            activeCamera = cam
                            val maxZ = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 8f
                            onZoomChange(state.zoomRatio.coerceIn(1f, maxZ), maxZ)
                        }.onFailure { err ->
                            onCaptureError(err.message ?: "Unable to start camera preview.")
                        }
                    }, executor)

                    onDispose {
                        runCatching { cameraProvider?.unbindAll() }
                    }
                }

                // Focus ring animation
                AnimatedVisibility(
                    visible = focusIndicator != null,
                    enter = fadeIn(tween(120)),
                    exit = fadeOut(tween(260))
                ) {
                    focusIndicator?.let { pt ->
                        val ringPx = with(density) { 58.dp.roundToPx() }
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((pt.x - ringPx / 2).roundToInt(), (pt.y - ringPx / 2).roundToInt()) }
                                .size(58.dp)
                                .border(2.dp, cs.primary, CircleShape)
                        )
                    }
                }
            }
        } else {
            // Permission Needed / Graceful Fallback State
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cs.background),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 420.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = "Camera Permission Needed",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Allow camera access to capture live GPS-stamped photos, or import an existing photo from your gallery.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onRequestCameraPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("gprs_grant_camera_button")
                        ) {
                            Text("Enable Camera")
                        }
                        OutlinedButton(
                            onClick = onImportPhoto,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("gprs_import_no_camera_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Import from Gallery")
                        }
                    }
                }
            }
        }

        // Subtle readability scrims using neutral dark gradient only over camera preview
        if (state.hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.50f), Color.Transparent)))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))))
            )
        }

        // Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = cs.surfaceContainerLow.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("gprs_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.gprs_back_desc),
                            tint = cs.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.work_faza_gprs_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = effectiveTemplate.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (state.hasCameraPermission) {
                        IconButton(
                            onClick = onCycleFlash,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gprs_flash_button")
                        ) {
                            val flashIcon = when (state.flashMode) {
                                GprsFlashMode.AUTO -> Icons.Rounded.FlashAuto
                                GprsFlashMode.ON -> Icons.Rounded.FlashOn
                                GprsFlashMode.OFF -> Icons.Rounded.FlashOff
                            }
                            Icon(
                                imageVector = flashIcon,
                                contentDescription = stringResource(R.string.gprs_flash_desc),
                                tint = if (state.flashMode == GprsFlashMode.ON) cs.primary else cs.onSurface
                            )
                        }
                        IconButton(
                            onClick = onCycleCaptureRotation,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gprs_camera_rotate_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Rotate capture orientation (${state.captureRotationDegrees}°)",
                                tint = if (state.captureRotationDegrees != 0) cs.primary else cs.onSurface
                            )
                        }
                    }
                    IconButton(
                        onClick = onRefreshLocation,
                        modifier = Modifier.testTag("gprs_refresh_gps_button")
                    ) {
                        if (state.isRefreshingLocation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = cs.primary
                            )
                        } else {
                            Icon(
                                imageVector = if (state.location.isAvailable) Icons.Rounded.MyLocation else Icons.Rounded.GpsOff,
                                contentDescription = "Refresh GPS",
                                tint = if (state.location.isAvailable) cs.primary else cs.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("gprs_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.gprs_settings_desc),
                            tint = cs.onSurface
                        )
                    }
                }
            }

            // Status pills (Location Permission / Offline / GPS Off)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!state.hasLocationPermission) {
                    GprsStatusChip(
                        icon = Icons.Rounded.LocationOn,
                        label = "Enable GPS",
                        onClick = onRequestLocationPermission
                    )
                } else if (!state.isLocationServiceEnabled && state.settings.gpsEnabled) {
                    GprsStatusChip(
                        icon = Icons.Rounded.GpsOff,
                        label = "Location Off",
                        onClick = onRefreshLocation
                    )
                }
                if (!state.isOnline) {
                    GprsStatusChip(
                        icon = Icons.Rounded.CloudOff,
                        label = "Offline Mode",
                        onClick = onOpenMap
                    )
                }
                if (state.captureRotationDegrees != 0) {
                    GprsStatusChip(
                        icon = Icons.AutoMirrored.Rounded.RotateRight,
                        label = "Rotate ${state.captureRotationDegrees}°",
                        onClick = onCycleCaptureRotation
                    )
                }
            }

            // Top overlay mode
            if (effectiveTemplate.overlayPosition == GprsOverlayPosition.TOP && state.settings.gpsEnabled) {
                GprsLiveOverlayCard(
                    location = state.location,
                    compassDegrees = state.compassDegrees.takeIf { state.hasCompassSensor },
                    template = effectiveTemplate,
                    settings = state.settings,
                    miniMapBitmap = miniMapBitmap
                )
            }
        }

        // Bottom Controls + Bottom Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (effectiveTemplate.overlayPosition == GprsOverlayPosition.BOTTOM && state.settings.gpsEnabled) {
                GprsLiveOverlayCard(
                    location = state.location,
                    compassDegrees = state.compassDegrees.takeIf { state.hasCompassSensor },
                    template = effectiveTemplate,
                    settings = state.settings,
                    miniMapBitmap = miniMapBitmap
                )
            }

            // Compact zoom slider
            if (state.hasCameraPermission && state.maxZoomRatio > 1.1f) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cs.surfaceContainerLow.copy(alpha = 0.86f)
                    ) {
                        Text(
                            text = String.format("%.1fx", state.zoomRatio),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Slider(
                        value = state.zoomRatio.coerceIn(1f, state.maxZoomRatio),
                        onValueChange = { onZoomChange(it, state.maxZoomRatio) },
                        valueRange = 1f..state.maxZoomRatio.coerceAtLeast(1.2f),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Action Dock + Shutter
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = cs.surfaceContainerLow.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GprsDockButton(
                        icon = Icons.Rounded.PhotoLibrary,
                        label = "Gallery",
                        onClick = onOpenGallery,
                        testTag = "gprs_gallery_button"
                    )
                    GprsDockButton(
                        icon = Icons.Rounded.DashboardCustomize,
                        label = "Templates",
                        onClick = onOpenTemplates,
                        testTag = "gprs_templates_button"
                    )

                    // Primary Shutter Button
                    Surface(
                        onClick = {
                            val capture = imageCapture ?: return@Surface
                            if (!state.hasCameraPermission || state.isCapturing) return@Surface
                            onShutterSound()
                            val tempFile = onCreateCaptureFile()
                            val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                            capture.takePicture(
                                outputOptions,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        onPhotoCaptured(tempFile)
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        onCaptureError(exception.message ?: "Photo capture failed.")
                                    }
                                }
                            )
                        },
                        enabled = state.hasCameraPermission && !state.isCapturing,
                        shape = CircleShape,
                        color = cs.primary,
                        border = BorderStroke(4.dp, cs.onPrimary.copy(alpha = 0.85f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(70.dp)
                            .testTag("gprs_capture_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isCapturing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    color = cs.onPrimary,
                                    strokeWidth = 3.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = stringResource(R.string.gprs_capture_desc),
                                    tint = cs.onPrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    GprsDockButton(
                        icon = Icons.Rounded.Map,
                        label = "Map",
                        onClick = onOpenMap,
                        testTag = "gprs_map_button"
                    )
                    GprsDockButton(
                        icon = if (state.hasCameraPermission) Icons.Rounded.Cameraswitch else Icons.Rounded.AddPhotoAlternate,
                        label = if (state.hasCameraPermission) "Flip" else "Import",
                        onClick = if (state.hasCameraPermission) onSwitchCamera else onImportPhoto,
                        testTag = "gprs_flip_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun GprsStatusChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = cs.primaryContainer.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun GprsDockButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = Modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = cs.onSurface,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
