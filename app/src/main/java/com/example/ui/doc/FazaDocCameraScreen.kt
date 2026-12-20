package com.example.ui.doc

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.rememberAdaptiveMetrics
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.doc.DocFilterPreset
import com.example.doc.DocScanMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.TimeUnit

@Composable
fun FazaDocCameraScreen(
    scanMode: DocScanMode,
    showCropAfterCapture: Boolean,
    defaultFilter: DocFilterPreset,
    onSelectScanMode: (DocScanMode) -> Unit,
    onSetShowCropAfterCapture: (Boolean) -> Unit,
    onSetDefaultFilter: (DocFilterPreset) -> Unit,
    onPhotoCaptured: (String) -> Unit,
    onImportGallery: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = rememberFazaDocPalette()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var showGrid by remember { mutableStateOf(true) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var exposureStep by remember { mutableIntStateOf(0) } // 0=Auto, 1=+1 EV, 2=+2 EV, -1=-1 EV
    var exposureBanner by remember { mutableStateOf<String?>(null) }
    var autoCaptureEnabled by remember { mutableStateOf(false) }
    var autoCountdown by remember { mutableIntStateOf(0) }
    var isCapturing by remember { mutableStateOf(false) }
    var showFlashPulse by remember { mutableStateOf(false) }
    var showScannerSettings by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var focusPointNormalized by remember { mutableStateOf<Offset?>(null) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    LaunchedEffect(flashMode) {
        imageCapture.flashMode = flashMode
    }

    // Apply real CameraX exposure compensation when exposureStep changes
    LaunchedEffect(exposureStep, boundCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        val state = cam.cameraInfo.exposureState
        if (state.isExposureCompensationSupported) {
            val range = state.exposureCompensationRange
            val targetIndex = when (exposureStep) {
                1 -> (range.upper / 3).coerceIn(range.lower, range.upper)
                2 -> ((range.upper * 2) / 3).coerceIn(range.lower, range.upper)
                -1 -> (range.lower / 3).coerceIn(range.lower, range.upper)
                else -> 0.coerceIn(range.lower, range.upper)
            }
            runCatching { cam.cameraControl.setExposureCompensationIndex(targetIndex) }
        }
    }

    LaunchedEffect(exposureBanner) {
        if (exposureBanner != null) {
            delay(1400L)
            exposureBanner = null
        }
    }

    LaunchedEffect(focusPointNormalized) {
        if (focusPointNormalized != null) {
            delay(1200L)
            focusPointNormalized = null
        }
    }

    fun triggerCapture() {
        if (isCapturing || !hasCameraPermission) return
        isCapturing = true
        showFlashPulse = true
        val dir = File(context.cacheDir, "faza_doc_captures").apply { mkdirs() }
        val photoFile = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        val executor = ContextCompat.getMainExecutor(context)
        imageCapture.takePicture(
            outputOptions,
            executor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturing = false
                    showFlashPulse = false
                    onPhotoCaptured(photoFile.absolutePath)
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e("FazaDocCamera", "Capture failed", exception)
                    isCapturing = false
                    showFlashPulse = false
                    cameraError = "Capture failed: ${exception.localizedMessage ?: "Camera unavailable"}"
                }
            }
        )
    }

    // Optional AUTO capture countdown (3..2..1 -> Capture)
    LaunchedEffect(autoCaptureEnabled, hasCameraPermission) {
        if (autoCaptureEnabled && hasCameraPermission) {
            for (sec in 3 downTo 1) {
                autoCountdown = sec
                delay(1000L)
                if (!autoCaptureEnabled) {
                    autoCountdown = 0
                    return@LaunchedEffect
                }
            }
            autoCountdown = 0
            autoCaptureEnabled = false
            triggerCapture()
        } else {
            autoCountdown = 0
        }
    }

    // Soft pulse for the emerald live status indicator
    val infiniteTransition = rememberInfiniteTransition(label = "live_dot")
    val liveDotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(FazaDocStudioColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
    val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
    val isCompactH = metrics.isCompactHeight
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .padding(horizontal = metrics.horizontalPadding, vertical = if (isCompactH) 4.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompactH) 6.dp else 12.dp)
    ) {
        // 1. Floating Top Studio Control Pill Bar (Back | Flash | Grid | Flip | Exposure | Settings)
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = FazaDocStudioColors.DockSurface,
            border = BorderStroke(1.dp, FazaDocStudioColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioCircleAction(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    active = false,
                    onClick = onBack,
                    modifier = Modifier.testTag("faza_doc_camera_back")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (metrics.isNarrowPhone) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioCircleAction(
                        icon = when (flashMode) {
                            ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
                            ImageCapture.FLASH_MODE_OFF -> Icons.Rounded.FlashOff
                            else -> Icons.Rounded.FlashAuto
                        },
                        contentDescription = "Flash mode",
                        active = flashMode == ImageCapture.FLASH_MODE_ON,
                        iconTint = when (flashMode) {
                            ImageCapture.FLASH_MODE_ON -> FazaDocStudioColors.Amber
                            ImageCapture.FLASH_MODE_OFF -> FazaDocStudioColors.TextMuted
                            else -> Color.White
                        },
                        onClick = {
                            flashMode = when (flashMode) {
                                ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                else -> ImageCapture.FLASH_MODE_AUTO
                            }
                        },
                        modifier = Modifier.testTag("faza_doc_camera_flash")
                    )

                    StudioCircleAction(
                        icon = if (showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                        contentDescription = "Toggle grid",
                        active = showGrid,
                        iconTint = if (showGrid) Color.White else FazaDocStudioColors.TextSecondary,
                        onClick = { showGrid = !showGrid },
                        modifier = Modifier.testTag("faza_doc_camera_grid")
                    )

                    StudioCircleAction(
                        icon = Icons.Rounded.Cameraswitch,
                        contentDescription = "Switch camera",
                        active = useFrontCamera,
                        onClick = { useFrontCamera = !useFrontCamera },
                        modifier = Modifier.testTag("faza_doc_camera_flip")
                    )

                    StudioCircleAction(
                        icon = Icons.Rounded.WbSunny,
                        contentDescription = "Exposure brightness",
                        active = exposureStep != 0,
                        iconTint = when {
                            exposureStep > 0 -> FazaDocStudioColors.Amber
                            exposureStep < 0 -> FazaDocStudioColors.CobaltGlow
                            else -> Color.White
                        },
                        onClick = {
                            exposureStep = when (exposureStep) {
                                0 -> 1
                                1 -> 2
                                2 -> -1
                                else -> 0
                            }
                            exposureBanner = when (exposureStep) {
                                1 -> "Exposure +1.0 EV"
                                2 -> "Exposure +2.0 EV"
                                -1 -> "Exposure -1.0 EV"
                                else -> "Exposure Auto"
                            }
                        },
                        modifier = Modifier.testTag("faza_doc_camera_exposure")
                    )
                }

                StudioCircleAction(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Scanner settings",
                    active = false,
                    onClick = { showScannerSettings = true },
                    modifier = Modifier.testTag("faza_doc_camera_settings")
                )
            }
        }

        // 2. Rounded Live Camera Viewfinder with Cobalt Frame, Reticle, Status Pill & DPI Badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF0E1219))
                .border(1.dp, FazaDocStudioColors.BorderStrong, RoundedCornerShape(26.dp))
                .pointerInput(hasCameraPermission, boundCamera, previewViewRef) {
                    detectTapGestures { offset ->
                        val cam = boundCamera ?: return@detectTapGestures
                        val pv = previewViewRef ?: return@detectTapGestures
                        if (size.width > 0 && size.height > 0) {
                            focusPointNormalized = Offset(
                                (offset.x / size.width).coerceIn(0.12f, 0.88f),
                                (offset.y / size.height).coerceIn(0.12f, 0.88f)
                            )
                            runCatching {
                                val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                                val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                    .build()
                                cam.cameraControl.startFocusAndMetering(action)
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                CameraXPreviewBox(
                    useFrontCamera = useFrontCamera,
                    imageCapture = imageCapture,
                    lifecycleOwner = lifecycleOwner,
                    onCameraReady = { cam, pv ->
                        boundCamera = cam
                        previewViewRef = pv
                        cameraError = null
                    },
                    onError = { cameraError = it }
                )

                // Optical Viewfinder Guide Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Subtle 3x3 alignment grid
                    if (showGrid) {
                        val gridColor = Color.White.copy(alpha = 0.20f)
                        val stroke = 0.85.dp.toPx()
                        drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = stroke)
                        drawLine(gridColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), strokeWidth = stroke)
                        drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = stroke)
                        drawLine(gridColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), strokeWidth = stroke)
                    }

                    // Mode-specific cobalt scanning guides
                    when (scanMode) {
                        DocScanMode.ID_CARD -> {
                            val cardW = w * 0.84f
                            val cardH = cardW / 1.586f
                            val left = (w - cardW) / 2f
                            val top = (h - cardH) / 2f
                            drawCobaltScanFrame(
                                left = left,
                                top = top,
                                width = cardW,
                                height = cardH,
                                cornerLen = 26.dp.toPx(),
                                cornerRadius = 16.dp.toPx()
                            )
                        }

                        DocScanMode.BOOK -> {
                            val padX = w * 0.06f
                            val padY = h * 0.08f
                            val frameW = w - padX * 2f
                            val frameH = h - padY * 2f
                            drawCobaltScanFrame(
                                left = padX,
                                top = padY,
                                width = frameW,
                                height = frameH,
                                cornerLen = 28.dp.toPx(),
                                cornerRadius = 16.dp.toPx()
                            )
                            val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                            drawLine(
                                color = FazaDocStudioColors.CobaltGlow.copy(alpha = 0.85f),
                                start = Offset(w / 2f, padY + 8.dp.toPx()),
                                end = Offset(w / 2f, padY + frameH - 8.dp.toPx()),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = dash
                            )
                        }

                        DocScanMode.SIGNATURE -> {
                            val boxW = w * 0.86f
                            val boxH = h * 0.28f
                            drawCobaltScanFrame(
                                left = (w - boxW) / 2f,
                                top = (h - boxH) / 2f,
                                width = boxW,
                                height = boxH,
                                cornerLen = 22.dp.toPx(),
                                cornerRadius = 14.dp.toPx()
                            )
                        }

                        else -> {
                            // Outer cobalt document detection frame with glowing corner brackets
                            val padX = w * 0.07f
                            val padY = h * 0.045f
                            drawCobaltScanFrame(
                                left = padX,
                                top = padY,
                                width = w - padX * 2f,
                                height = h - padY * 2f,
                                cornerLen = 28.dp.toPx(),
                                cornerRadius = 18.dp.toPx()
                            )

                            // Crisp white center focus reticle (or tap-to-focus coordinate)
                            val focusNorm = focusPointNormalized
                            val cx = if (focusNorm != null) focusNorm.x * w else w * 0.56f
                            val cy = if (focusNorm != null) focusNorm.y * h else h * 0.55f
                            drawFocusReticle(center = Offset(cx, cy))
                        }
                    }
                }

                // Top-center frosted live status pill with glowing emerald dot
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = FazaDocStudioColors.FrostedOverlay,
                    border = BorderStroke(1.dp, FazaDocStudioColors.BorderStrong),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(FazaDocStudioColors.Emerald.copy(alpha = liveDotAlpha))
                        )
                        Text(
                            text = when (scanMode) {
                                DocScanMode.ID_CARD -> "Align ID Card inside frame"
                                DocScanMode.BOOK -> "Align book spine on center line"
                                DocScanMode.SIGNATURE -> "Frame signature inside box"
                                DocScanMode.PHOTO -> "Ready for HD photo capture"
                                DocScanMode.DOCUMENT -> "Hold steady to scan document"
                            },
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Exposure feedback toast pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = exposureBanner != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp, start = 12.dp, end = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = FazaDocStudioColors.Cobalt.copy(alpha = 0.92f)
                    ) {
                        Text(
                            text = exposureBanner.orEmpty(),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                // Bottom-right monospace quality badge (matches reference "DOC · 300 DPI")
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = FazaDocStudioColors.FrostedOverlay,
                    border = BorderStroke(1.dp, FazaDocStudioColors.Border),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = when (scanMode) {
                            DocScanMode.DOCUMENT -> "DOC  ·  300 DPI"
                            DocScanMode.ID_CARD -> "ID  ·  300 DPI"
                            DocScanMode.BOOK -> "BOOK  ·  300 DPI"
                            DocScanMode.SIGNATURE -> "SIGN  ·  HD"
                            DocScanMode.PHOTO -> "PHOTO  ·  HD"
                        },
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp,
                        color = FazaDocStudioColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Auto capture countdown badge
                androidx.compose.animation.AnimatedVisibility(
                    visible = autoCountdown > 0,
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = FazaDocStudioColors.Cobalt.copy(alpha = 0.92f),
                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.7f)),
                        modifier = Modifier.size(78.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$autoCountdown",
                                fontFamily = OutfitFontFamily,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Shutter flash pulse
                androidx.compose.animation.AnimatedVisibility(
                    visible = showFlashPulse,
                    enter = fadeIn(tween(80)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.65f))
                    )
                }

                // Error fallback overlay
                if (cameraError != null) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = FazaDocStudioColors.DockSurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, FazaDocStudioColors.BorderStrong),
                        modifier = Modifier
                            .padding(20.dp)
                            .widthIn(max = 420.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = cameraError ?: "Camera unavailable",
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = onImportGallery,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FazaDocStudioColors.Cobalt),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Import from Gallery")
                            }
                        }
                    }
                }
            } else {
                // Premium Camera Permission Empty State
                @OptIn(ExperimentalLayoutApi::class)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(if (isCompactH) 16.dp else 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompactH) 60.dp else 76.dp)
                            .clip(CircleShape)
                            .background(FazaDocStudioColors.Cobalt.copy(alpha = 0.16f))
                            .border(1.5.dp, FazaDocStudioColors.CobaltBright.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = FazaDocStudioColors.CobaltGlow,
                            modifier = Modifier.size(if (isCompactH) 28.dp else 34.dp)
                        )
                    }
                    Text(
                        text = "Camera Access Needed",
                        fontFamily = OutfitFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Allow Camera permission to scan receipts, contracts, and IDs directly—or import existing photos from your Gallery.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FazaDocStudioColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FazaDocStudioColors.Cobalt),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Allow Camera", fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onImportGallery,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, FazaDocStudioColors.BorderStrong),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Gallery", color = Color.White, fontFamily = OutfitFontFamily)
                        }
                    }
                }
            }
        }

        // 3. Rounded Mode Selector Pill Rail (Photo | ID Card | Document | Book | Signature)
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = FazaDocStudioColors.DockSurface,
            border = BorderStroke(1.dp, FazaDocStudioColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DocScanMode.entries.forEach { mode ->
                    val selected = scanMode == mode
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) FazaDocStudioColors.Cobalt else Color.Transparent,
                        animationSpec = tween(220),
                        label = "mode_pill_bg"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) Color.White else FazaDocStudioColors.TextSecondary,
                        animationSpec = tween(220),
                        label = "mode_pill_text"
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .background(pillColor)
                            .clickable(role = Role.Tab) { onSelectScanMode(mode) }
                            .padding(horizontal = 15.dp, vertical = 10.dp)
                            .testTag("faza_doc_mode_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            fontFamily = OutfitFontFamily,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. Elevated Bottom Capture Dock Card (AUTO | Concentric Cobalt Shutter | GALLERY)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = FazaDocStudioColors.DockSurface,
            border = BorderStroke(1.dp, FazaDocStudioColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            val shutterOuterSize = if (isCompactH) 64.dp else 78.dp
            val shutterInnerSize = if (isCompactH) 48.dp else 58.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (metrics.isNarrowPhone) 12.dp else 24.dp,
                        vertical = if (isCompactH) 8.dp else 14.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // AUTO toggle
                DockSideAction(
                    icon = Icons.Rounded.Timer,
                    label = if (autoCaptureEnabled) "AUTO ON" else "AUTO",
                    active = autoCaptureEnabled,
                    onClick = { autoCaptureEnabled = !autoCaptureEnabled },
                    modifier = Modifier.testTag("faza_doc_camera_auto")
                )

                // Prominent Concentric Cobalt Shutter Button with Spring Press Feedback
                val shutterInteraction = remember { MutableInteractionSource() }
                val isPressed by shutterInteraction.collectIsPressedAsState()
                val shutterScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.91f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "shutter_scale"
                )

                Box(
                    modifier = Modifier
                        .size(shutterOuterSize)
                        .scale(shutterScale)
                        .clip(CircleShape)
                        .background(FazaDocStudioColors.Cobalt.copy(alpha = 0.22f))
                        .border(2.5.dp, FazaDocStudioColors.Cobalt, CircleShape)
                        .clickable(
                            interactionSource = shutterInteraction,
                            indication = null,
                            enabled = !isCapturing && hasCameraPermission
                        ) { triggerCapture() }
                        .testTag("faza_doc_camera_shutter"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(shutterInnerSize)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        FazaDocStudioColors.CobaltBright,
                                        FazaDocStudioColors.Cobalt
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCapturing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Capture document",
                                tint = Color.White,
                                modifier = Modifier.size(if (isCompactH) 22.dp else 26.dp)
                            )
                        }
                    }
                }

                // GALLERY import button
                DockSideAction(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = "GALLERY",
                    active = false,
                    onClick = onImportGallery,
                    modifier = Modifier.testTag("faza_doc_camera_gallery")
                )
            }
        }
    }
    }

    if (showScannerSettings) {
        AlertDialog(
            onDismissRequest = { showScannerSettings = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Scanner Settings",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Auto Crop Preview",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Review corners right after scanning",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = showCropAfterCapture,
                                onCheckedChange = onSetShowCropAfterCapture,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = palette.accent,
                                    checkedThumbColor = Color.White
                                )
                            )
                        }
                    }

                    Text(
                        text = "DEFAULT SCAN FILTER",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        color = palette.textMuted
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DocFilterPreset.entries.forEach { preset ->
                            val selected = preset == defaultFilter
                            Surface(
                                onClick = { onSetDefaultFilter(preset) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) palette.accentContainer else palette.surfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.accent.copy(alpha = 0.55f) else palette.hairline
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = preset.label,
                                        fontFamily = OutfitFontFamily,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) palette.textPrimary else palette.textSecondary
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = palette.accentSoft,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showScannerSettings = false }) {
                    Text(
                        text = "Done",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentSoft
                    )
                }
            }
        )
    }
}

@Composable
private fun StudioCircleAction(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    iconTint: Color = Color.White,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (active) FazaDocStudioColors.PillActive else FazaDocStudioColors.PillSurface,
        animationSpec = tween(200),
        label = "studio_circle_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) FazaDocStudioColors.CobaltBright.copy(alpha = 0.55f) else FazaDocStudioColors.Border,
        animationSpec = tween(200),
        label = "studio_circle_border"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DockSideAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(
        targetValue = if (active) FazaDocStudioColors.CobaltGlow else Color.White,
        animationSpec = tween(200),
        label = "dock_side_tint"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) FazaDocStudioColors.PillActive.copy(alpha = 0.65f) else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            fontFamily = OutfitFontFamily,
            fontSize = 11.sp,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun DrawScope.drawCobaltScanFrame(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    cornerLen: Float,
    cornerRadius: Float
) {
    val right = left + width
    val bottom = top + height

    // Hairline cobalt perimeter rectangle
    drawRoundRect(
        color = FazaDocStudioColors.CobaltBright.copy(alpha = 0.42f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
        style = Stroke(width = 1.dp.toPx())
    )

    // 4 glowing rounded corner L-brackets
    val glowStroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val mainStroke = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val glowColor = FazaDocStudioColors.Cobalt.copy(alpha = 0.28f)
    val mainColor = FazaDocStudioColors.CobaltBright

    val corners = listOf(
        // Top-Left
        Path().apply {
            moveTo(left, top + cornerLen)
            lineTo(left, top + cornerRadius)
            quadraticTo(left, top, left + cornerRadius, top)
            lineTo(left + cornerLen, top)
        },
        // Top-Right
        Path().apply {
            moveTo(right - cornerLen, top)
            lineTo(right - cornerRadius, top)
            quadraticTo(right, top, right, top + cornerRadius)
            lineTo(right, top + cornerLen)
        },
        // Bottom-Left
        Path().apply {
            moveTo(left, bottom - cornerLen)
            lineTo(left, bottom - cornerRadius)
            quadraticTo(left, bottom, left + cornerRadius, bottom)
            lineTo(left + cornerLen, bottom)
        },
        // Bottom-Right
        Path().apply {
            moveTo(right - cornerLen, bottom)
            lineTo(right - cornerRadius, bottom)
            quadraticTo(right, bottom, right, bottom - cornerRadius)
            lineTo(right, bottom - cornerLen)
        }
    )

    corners.forEach { path ->
        drawPath(path = path, color = glowColor, style = glowStroke)
        drawPath(path = path, color = mainColor, style = mainStroke)
    }
}

private fun DrawScope.drawFocusReticle(center: Offset) {
    val cx = center.x
    val cy = center.y
    val circleRadius = 18.dp.toPx()
    val stroke = 2.2.dp.toPx()

    // Crisp center focus ring
    drawCircle(
        color = Color.White.copy(alpha = 0.90f),
        radius = circleRadius,
        center = center,
        style = Stroke(width = stroke)
    )

    // 4 rounded white L-brackets around the focus circle
    val half = 44.dp.toPx()
    val arm = 15.dp.toPx()
    val rad = 6.dp.toPx()
    val bracketStroke = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val color = Color.White.copy(alpha = 0.88f)

    val tl = Path().apply {
        moveTo(cx - half, cy - half + arm)
        lineTo(cx - half, cy - half + rad)
        quadraticTo(cx - half, cy - half, cx - half + rad, cy - half)
        lineTo(cx - half + arm, cy - half)
    }
    val tr = Path().apply {
        moveTo(cx + half - arm, cy - half)
        lineTo(cx + half - rad, cy - half)
        quadraticTo(cx + half, cy - half, cx + half, cy - half + rad)
        lineTo(cx + half, cy - half + arm)
    }
    val bl = Path().apply {
        moveTo(cx - half, cy + half - arm)
        lineTo(cx - half, cy + half - rad)
        quadraticTo(cx - half, cy + half, cx - half + rad, cy + half)
        lineTo(cx - half + arm, cy + half)
    }
    val br = Path().apply {
        moveTo(cx + half - arm, cy + half)
        lineTo(cx + half - rad, cy + half)
        quadraticTo(cx + half, cy + half, cx + half, cy + half - rad)
        lineTo(cx + half, cy + half - arm)
    }

    drawPath(tl, color, style = bracketStroke)
    drawPath(tr, color, style = bracketStroke)
    drawPath(bl, color, style = bracketStroke)
    drawPath(br, color, style = bracketStroke)
}

@Composable
private fun CameraXPreviewBox(
    useFrontCamera: Boolean,
    imageCapture: ImageCapture,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onCameraReady: (Camera, PreviewView) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(useFrontCamera, lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var providerRef: ProcessCameraProvider? = null
        cameraProviderFuture.addListener(
            {
                runCatching {
                    val provider = cameraProviderFuture.get()
                    providerRef = provider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val selector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                    onCameraReady(camera, previewView)
                }.onFailure { err ->
                    Log.e("FazaDocCamera", "Unable to bind CameraX", err)
                    onError("Camera unavailable on this device. You can import from Gallery.")
                }
            },
            executor
        )
        onDispose {
            runCatching { providerRef?.unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}
