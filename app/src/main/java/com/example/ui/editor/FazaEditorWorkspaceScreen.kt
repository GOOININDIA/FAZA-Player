package com.example.ui.editor

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Details
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.editor.BackgroundRemovalMode
import com.example.editor.BrushStroke
import com.example.editor.CropAspectPreset
import com.example.editor.EditorEditState
import com.example.editor.EditorExportResolution
import com.example.editor.EditorExportUiState
import com.example.editor.EditorPreset
import com.example.editor.EditorToolCategory
import com.example.editor.HslColorBand
import com.example.editor.MaskType
import com.example.editor.NormalizedPoint
import com.example.editor.SpotEdit
import com.example.editor.SpotToolMode
import com.example.editor.WhiteBalancePreset
import com.example.photos.PhotoOutputFormat
import com.example.photos.PhotoSourceInfo
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun FazaEditorWorkspaceScreen(
    sourceInfo: PhotoSourceInfo?,
    originalBitmap: Bitmap?,
    editedBitmap: Bitmap?,
    isLoadingSession: Boolean,
    isRenderingPreview: Boolean,
    editState: EditorEditState,
    customPresets: List<EditorPreset>,
    canUndo: Boolean,
    canRedo: Boolean,
    exportState: EditorExportUiState,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit = {},
    onCommitUndo: (EditorEditState) -> Unit = {},
    onCropModeChanged: (Boolean) -> Unit = {},
    onMaskOverlayPreviewChanged: (String?) -> Unit = {},
    onApplyWhiteBalancePreset: (WhiteBalancePreset) -> Unit = {},
    onPickWhiteBalanceAt: (Float, Float) -> Unit = { _, _ -> },
    onPickColorRangeAt: (String, Float, Float) -> Unit = { _, _, _ -> },
    onPickHslBandAt: (Float, Float) -> HslColorBand? = { _, _ -> null },
    onApplyGeometryPreset: (String) -> Unit = {},
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onResetAll: () -> Unit,
    onAutoAdjust: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onExport: (
        format: PhotoOutputFormat,
        qualityPercent: Int,
        resolution: EditorExportResolution,
        customW: Int,
        customH: Int,
        preserveOriginal: Boolean
    ) -> Unit,
    onResetExportState: () -> Unit,
    onBack: () -> Unit
) {
    var selectedCategory by rememberSaveable { mutableStateOf(EditorToolCategory.LIGHT) }
    var isComparingOriginal by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    // Interactive workspace state
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var activeMaskId by remember { mutableStateOf<String?>(null) }
    var activeSpotTool by remember { mutableStateOf(SpotToolMode.CONTENT_REMOVE) }
    var spotRadius by remember { mutableFloatStateOf(0.04f) }
    var cloneSource by remember { mutableStateOf<Offset?>(null) }
    var brushEraseMode by remember { mutableStateOf(false) }
    var maskBrushRadius by remember { mutableFloatStateOf(0.06f) }
    var selectedOverlayId by remember { mutableStateOf<String?>(null) }

    var selectedHslBand by remember { mutableStateOf(HslColorBand.RED) }
    var isWbPickerActive by remember { mutableStateOf(false) }
    var isHslPickerActive by remember { mutableStateOf(false) }
    var isBlurFocusPickerActive by remember { mutableStateOf(false) }
    var isColorRangePickerActive by remember { mutableStateOf(false) }
    var showMaskOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(selectedCategory) {
        onCropModeChanged(selectedCategory == EditorToolCategory.CROP)
        if (selectedCategory != EditorToolCategory.COLOR) isWbPickerActive = false
        if (selectedCategory != EditorToolCategory.HSL) isHslPickerActive = false
        if (selectedCategory != EditorToolCategory.BLUR) isBlurFocusPickerActive = false
        if (selectedCategory != EditorToolCategory.MASKS) isColorRangePickerActive = false
    }
    LaunchedEffect(selectedCategory, showMaskOverlay, activeMaskId, editState.masks) {
        val resolvedMaskId = activeMaskId ?: editState.masks.firstOrNull()?.id
        val overlayTarget = if (selectedCategory == EditorToolCategory.MASKS && showMaskOverlay) resolvedMaskId else null
        onMaskOverlayPreviewChanged(overlayTarget)
    }
    DisposableEffect(Unit) {
        onDispose {
            onCropModeChanged(false)
            onMaskOverlayPreviewChanged(null)
        }
    }

    BackHandler {
        if (showExportSheet) {
            showExportSheet = false
        } else {
            onBack()
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Edits?") },
            text = { Text("This clears all color, light, crop, mask, retouch, and filter adjustments. Your original photo stays safe.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAll()
                        zoomScale = 1f
                        panOffset = Offset.Zero
                        showResetConfirm = false
                    }
                ) { Text("Reset All") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }

    val studioBg = Color(0xFF0A0B0F)
    val studioPanelBg = Color(0xFF12141B)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(studioBg)
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val sideBySideStudio = metrics.availableWidth > metrics.availableHeight || metrics.isTabletOrFoldable

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
        ) {
            // Top Studio Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(studioPanelBg)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("faza_editor_workspace_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to gallery",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.testTag("faza_editor_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo",
                            tint = if (canUndo) Color.White else Color(0xFF4F5466)
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier.testTag("faza_editor_redo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo",
                            tint = if (canRedo) Color.White else Color(0xFF4F5466)
                        )
                    }
                    IconButton(
                        onClick = { showResetConfirm = true },
                        enabled = editState.hasAnyEdits(),
                        modifier = Modifier.testTag("faza_editor_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset all edits",
                            tint = if (editState.hasAnyEdits()) Color.White else Color(0xFF4F5466)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { isComparingOriginal = !isComparingOriginal },
                        modifier = Modifier.testTag("faza_editor_compare_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Compare,
                            contentDescription = "Compare original vs edited",
                            tint = if (isComparingOriginal) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                    IconButton(
                        onClick = onAutoAdjust,
                        modifier = Modifier.testTag("faza_editor_auto_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Auto adjust",
                            tint = Color.White
                        )
                    }
                    Surface(
                        onClick = {
                            onResetExportState()
                            showExportSheet = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("faza_editor_export_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SaveAlt,
                                contentDescription = "Export photo",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Export",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            // Main Studio Body (Stacked on phones, Split side-by-side on tablets/landscape)
            if (sideBySideStudio) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    EditorInteractiveCanvas(
                        originalBitmap = originalBitmap,
                        editedBitmap = editedBitmap,
                        isLoadingSession = isLoadingSession,
                        isRenderingPreview = isRenderingPreview,
                        isComparingOriginal = isComparingOriginal,
                        selectedCategory = selectedCategory,
                        editState = editState,
                        activeMaskId = activeMaskId,
                        activeSpotTool = activeSpotTool,
                        spotRadius = spotRadius,
                        cloneSource = cloneSource,
                        brushEraseMode = brushEraseMode,
                        maskBrushRadius = maskBrushRadius,
                        selectedOverlayId = selectedOverlayId,
                        isPickerActive = isWbPickerActive || isHslPickerActive || isBlurFocusPickerActive || isColorRangePickerActive,
                        zoomScale = zoomScale,
                        panOffset = panOffset,
                        onZoomPanChange = { z, p ->
                            zoomScale = z
                            panOffset = p
                        },
                        onCompareHoldChanged = { isComparingOriginal = it },
                        onCanvasPickerTap = { norm ->
                            when {
                                isWbPickerActive -> {
                                    onPickWhiteBalanceAt(norm.x, norm.y)
                                    isWbPickerActive = false
                                }
                                isHslPickerActive -> {
                                    onPickHslBandAt(norm.x, norm.y)?.let { selectedHslBand = it }
                                    isHslPickerActive = false
                                }
                                isBlurFocusPickerActive -> {
                                    onUpdateState(
                                        editState.copy(
                                            blurFocusSubject = false,
                                            blurFocusX = norm.x,
                                            blurFocusY = norm.y
                                        ),
                                        true
                                    )
                                }
                                isColorRangePickerActive -> {
                                    val targetId = activeMaskId ?: editState.masks.firstOrNull()?.id
                                    if (targetId != null) {
                                        onPickColorRangeAt(targetId, norm.x, norm.y)
                                    }
                                    isColorRangePickerActive = false
                                }
                            }
                        },
                        onUpdateState = onUpdateState,
                        onCommitUndo = onCommitUndo,
                        onCloneSourcePicked = { cloneSource = it },
                        onSelectOverlay = { selectedOverlayId = it },
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(studioPanelBg)
                    ) {
                        EditorCategoryStrip(
                            selectedCategory = selectedCategory,
                            onSelectCategory = { selectedCategory = it }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            FazaEditorToolPanelContent(
                                category = selectedCategory,
                                editState = editState,
                                customPresets = customPresets,
                                activeMaskId = activeMaskId,
                                activeSpotTool = activeSpotTool,
                                spotRadius = spotRadius,
                                cloneSourceSet = cloneSource != null,
                                brushEraseMode = brushEraseMode,
                                maskBrushRadius = maskBrushRadius,
                                selectedOverlayId = selectedOverlayId,
                                sourceAspectRatio = resolveSourceAspect(sourceInfo, editState.rotationSteps90),
                                selectedHslBand = selectedHslBand,
                                isWbPickerActive = isWbPickerActive,
                                isHslPickerActive = isHslPickerActive,
                                isBlurFocusPickerActive = isBlurFocusPickerActive,
                                isColorRangePickerActive = isColorRangePickerActive,
                                showMaskOverlay = showMaskOverlay,
                                onSelectCategory = { selectedCategory = it },
                                onSelectHslBand = { selectedHslBand = it },
                                onToggleWbPicker = { isWbPickerActive = !isWbPickerActive },
                                onToggleHslPicker = { isHslPickerActive = !isHslPickerActive },
                                onToggleBlurFocusPicker = { isBlurFocusPickerActive = !isBlurFocusPickerActive },
                                onToggleColorRangePicker = { isColorRangePickerActive = !isColorRangePickerActive },
                                onToggleMaskOverlay = { showMaskOverlay = !showMaskOverlay },
                                onApplyWbPreset = onApplyWhiteBalancePreset,
                                onApplyGeometryPreset = onApplyGeometryPreset,
                                onUpdateState = onUpdateState,
                                onSliderDragFinished = onSliderDragFinished,
                                onAutoAdjust = onAutoAdjust,
                                onSaveCustomPreset = onSaveCustomPreset,
                                onDeleteCustomPreset = onDeleteCustomPreset,
                                onSelectMask = { activeMaskId = it },
                                onSelectSpotTool = { activeSpotTool = it },
                                onSpotRadiusChange = { spotRadius = it },
                                onToggleBrushErase = { brushEraseMode = it },
                                onMaskBrushRadiusChange = { maskBrushRadius = it },
                                onSelectOverlay = { selectedOverlayId = it }
                            )
                        }
                    }
                }
            } else {
                // Portrait Mobile Layout: Canvas top + Categorized Studio Controls bottom
                EditorInteractiveCanvas(
                    originalBitmap = originalBitmap,
                    editedBitmap = editedBitmap,
                    isLoadingSession = isLoadingSession,
                    isRenderingPreview = isRenderingPreview,
                    isComparingOriginal = isComparingOriginal,
                    selectedCategory = selectedCategory,
                    editState = editState,
                    activeMaskId = activeMaskId,
                    activeSpotTool = activeSpotTool,
                    spotRadius = spotRadius,
                    cloneSource = cloneSource,
                    brushEraseMode = brushEraseMode,
                    maskBrushRadius = maskBrushRadius,
                    selectedOverlayId = selectedOverlayId,
                    isPickerActive = isWbPickerActive || isHslPickerActive || isBlurFocusPickerActive || isColorRangePickerActive,
                    zoomScale = zoomScale,
                    panOffset = panOffset,
                    onZoomPanChange = { z, p ->
                        zoomScale = z
                        panOffset = p
                    },
                    onCompareHoldChanged = { isComparingOriginal = it },
                    onCanvasPickerTap = { norm ->
                        when {
                            isWbPickerActive -> {
                                onPickWhiteBalanceAt(norm.x, norm.y)
                                isWbPickerActive = false
                            }
                            isHslPickerActive -> {
                                onPickHslBandAt(norm.x, norm.y)?.let { selectedHslBand = it }
                                isHslPickerActive = false
                            }
                            isBlurFocusPickerActive -> {
                                onUpdateState(
                                    editState.copy(
                                        blurFocusSubject = false,
                                        blurFocusX = norm.x,
                                        blurFocusY = norm.y
                                    ),
                                    true
                                )
                            }
                            isColorRangePickerActive -> {
                                val targetId = activeMaskId ?: editState.masks.firstOrNull()?.id
                                if (targetId != null) {
                                    onPickColorRangeAt(targetId, norm.x, norm.y)
                                }
                                isColorRangePickerActive = false
                            }
                        }
                    },
                    onUpdateState = onUpdateState,
                    onCommitUndo = onCommitUndo,
                    onCloneSourcePicked = { cloneSource = it },
                    onSelectOverlay = { selectedOverlayId = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = studioPanelBg,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp, max = 330.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            FazaEditorToolPanelContent(
                                category = selectedCategory,
                                editState = editState,
                                customPresets = customPresets,
                                activeMaskId = activeMaskId,
                                activeSpotTool = activeSpotTool,
                                spotRadius = spotRadius,
                                cloneSourceSet = cloneSource != null,
                                brushEraseMode = brushEraseMode,
                                maskBrushRadius = maskBrushRadius,
                                selectedOverlayId = selectedOverlayId,
                                sourceAspectRatio = resolveSourceAspect(sourceInfo, editState.rotationSteps90),
                                selectedHslBand = selectedHslBand,
                                isWbPickerActive = isWbPickerActive,
                                isHslPickerActive = isHslPickerActive,
                                isBlurFocusPickerActive = isBlurFocusPickerActive,
                                isColorRangePickerActive = isColorRangePickerActive,
                                showMaskOverlay = showMaskOverlay,
                                onSelectCategory = { selectedCategory = it },
                                onSelectHslBand = { selectedHslBand = it },
                                onToggleWbPicker = { isWbPickerActive = !isWbPickerActive },
                                onToggleHslPicker = { isHslPickerActive = !isHslPickerActive },
                                onToggleBlurFocusPicker = { isBlurFocusPickerActive = !isBlurFocusPickerActive },
                                onToggleColorRangePicker = { isColorRangePickerActive = !isColorRangePickerActive },
                                onToggleMaskOverlay = { showMaskOverlay = !showMaskOverlay },
                                onApplyWbPreset = onApplyWhiteBalancePreset,
                                onApplyGeometryPreset = onApplyGeometryPreset,
                                onUpdateState = onUpdateState,
                                onSliderDragFinished = onSliderDragFinished,
                                onAutoAdjust = onAutoAdjust,
                                onSaveCustomPreset = onSaveCustomPreset,
                                onDeleteCustomPreset = onDeleteCustomPreset,
                                onSelectMask = { activeMaskId = it },
                                onSelectSpotTool = { activeSpotTool = it },
                                onSpotRadiusChange = { spotRadius = it },
                                onToggleBrushErase = { brushEraseMode = it },
                                onMaskBrushRadiusChange = { maskBrushRadius = it },
                                onSelectOverlay = { selectedOverlayId = it }
                            )
                        }

                        EditorCategoryStrip(
                            selectedCategory = selectedCategory,
                            onSelectCategory = { selectedCategory = it }
                        )
                    }
                }
            }
        }

        // Export Modal Sheet
        AnimatedVisibility(
            visible = showExportSheet && sourceInfo != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = { showExportSheet = false }),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .clickable(enabled = false, onClick = {})
                ) {
                    if (sourceInfo != null) {
                        FazaEditorExportSheet(
                            sourceInfo = sourceInfo,
                            defaultResizeWidth = editState.resizeWidth,
                            defaultResizeHeight = editState.resizeHeight,
                            hasAlphaTransparency = editState.bgRemovalMode == BackgroundRemovalMode.TRANSPARENT,
                            exportState = exportState,
                            onExport = { fmt, q, res, cw, ch, keep ->
                                onExport(fmt, q, res, cw, ch, keep)
                            },
                            onResetExportState = onResetExportState,
                            onDismiss = { showExportSheet = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorInteractiveCanvas(
    originalBitmap: Bitmap?,
    editedBitmap: Bitmap?,
    isLoadingSession: Boolean,
    isRenderingPreview: Boolean,
    isComparingOriginal: Boolean,
    selectedCategory: EditorToolCategory,
    editState: EditorEditState,
    activeMaskId: String?,
    activeSpotTool: SpotToolMode,
    spotRadius: Float,
    cloneSource: Offset?,
    brushEraseMode: Boolean,
    maskBrushRadius: Float,
    selectedOverlayId: String?,
    isPickerActive: Boolean = false,
    zoomScale: Float,
    panOffset: Offset,
    onZoomPanChange: (Float, Offset) -> Unit,
    onCompareHoldChanged: (Boolean) -> Unit,
    onCanvasPickerTap: (Offset) -> Unit = {},
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onCommitUndo: (EditorEditState) -> Unit,
    onCloneSourcePicked: (Offset) -> Unit,
    onSelectOverlay: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val canvasPadDp = 10.dp
    val canvasPadPx = with(density) { canvasPadDp.toPx() }
    val hitTolerancePx = with(density) { 28.dp.toPx() }

    val displayBitmap = if (isComparingOriginal) originalBitmap ?: editedBitmap else editedBitmap ?: originalBitmap

    // Tool-aware interaction mode
    val activeMask = remember(editState.masks, activeMaskId) {
        editState.masks.firstOrNull { it.id == activeMaskId } ?: editState.masks.firstOrNull()
    }
    val interactiveBrush = selectedCategory == EditorToolCategory.MASKS &&
        activeMask != null &&
        (activeMask.type == MaskType.BRUSH || activeMask.type == MaskType.LINEAR_GRADIENT || activeMask.type == MaskType.RADIAL_GRADIENT)
    val interactiveCrop = selectedCategory == EditorToolCategory.CROP
    val interactiveRetouch = selectedCategory == EditorToolCategory.RETOUCH
    val interactiveOverlayDrag = selectedCategory == EditorToolCategory.OVERLAYS &&
        (editState.textOverlays.isNotEmpty() || editState.stickerOverlays.isNotEmpty())

    var activeBrushStrokePreview by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }

    val latestEditState by rememberUpdatedState(editState)
    val latestZoom by rememberUpdatedState(zoomScale)
    val latestPan by rememberUpdatedState(panOffset)
    val latestActiveMask by rememberUpdatedState(activeMask)
    val latestDisplayBitmap by rememberUpdatedState(displayBitmap)
    val latestSelectedOverlayId by rememberUpdatedState(selectedOverlayId)
    val latestMaskBrushRadius by rememberUpdatedState(maskBrushRadius)
    val latestSpotRadius by rememberUpdatedState(spotRadius)
    val latestCloneSource by rememberUpdatedState(cloneSource)
    val latestActiveSpotTool by rememberUpdatedState(activeSpotTool)
    val latestBrushEraseMode by rememberUpdatedState(brushEraseMode)
    val latestIsPickerActive by rememberUpdatedState(isPickerActive)
    val latestOnCanvasPickerTap by rememberUpdatedState(onCanvasPickerTap)

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { boxSize = it }
            .pointerInput(interactiveBrush, interactiveCrop, interactiveOverlayDrag, boxSize) {
                if (!interactiveBrush && !interactiveCrop && !interactiveOverlayDrag) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val z = latestZoom
                            val p = latestPan
                            if (abs(zoomChange - 1f) > 0.004f || (z > 1.02f && panChange != Offset.Zero)) {
                                val nextZoom = (z * zoomChange).coerceIn(1f, 6f)
                                val maxPanX = (boxSize.width * (nextZoom - 1f)) * 0.5f
                                val maxPanY = (boxSize.height * (nextZoom - 1f)) * 0.5f
                                val nextPan = if (nextZoom <= 1.01f) {
                                    Offset.Zero
                                } else {
                                    Offset(
                                        x = (p.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                        y = (p.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                    )
                                }
                                onZoomPanChange(nextZoom, nextPan)
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
            }
            .pointerInput(selectedCategory, boxSize) {
                detectTapGestures(
                    onDoubleTap = {
                        onZoomPanChange(1f, Offset.Zero)
                    },
                    onLongPress = { pos ->
                        if (boxSize.width > 0 && boxSize.height > 0) {
                            if (interactiveRetouch && latestActiveSpotTool == SpotToolMode.CLONE_STAMP) {
                                val norm = boxPosToNormalizedImage(
                                    pos = pos,
                                    boxW = boxSize.width.toFloat(),
                                    boxH = boxSize.height.toFloat(),
                                    padPx = canvasPadPx,
                                    zoomScale = latestZoom,
                                    panOffset = latestPan,
                                    bitmap = latestDisplayBitmap
                                )
                                onCloneSourcePicked(norm)
                            } else if (!interactiveCrop && !interactiveBrush && !interactiveOverlayDrag && !interactiveRetouch && !latestIsPickerActive) {
                                onCompareHoldChanged(true)
                            }
                        }
                    },
                    onPress = {
                        tryAwaitRelease()
                        onCompareHoldChanged(false)
                    },
                    onTap = { pos ->
                        if (boxSize.width > 0 && boxSize.height > 0) {
                            if (latestIsPickerActive) {
                                val norm = boxPosToNormalizedImage(
                                    pos = pos,
                                    boxW = boxSize.width.toFloat(),
                                    boxH = boxSize.height.toFloat(),
                                    padPx = canvasPadPx,
                                    zoomScale = latestZoom,
                                    panOffset = latestPan,
                                    bitmap = latestDisplayBitmap
                                )
                                latestOnCanvasPickerTap(norm)
                            } else if (interactiveRetouch) {
                                val norm = boxPosToNormalizedImage(
                                    pos = pos,
                                    boxW = boxSize.width.toFloat(),
                                    boxH = boxSize.height.toFloat(),
                                    padPx = canvasPadPx,
                                    zoomScale = latestZoom,
                                    panOffset = latestPan,
                                    bitmap = latestDisplayBitmap
                                )
                                val src = latestCloneSource ?: Offset((norm.x - 0.1f).coerceIn(0f, 1f), norm.y)
                                val spot = SpotEdit(
                                    mode = latestActiveSpotTool,
                                    targetX = norm.x,
                                    targetY = norm.y,
                                    sourceX = src.x,
                                    sourceY = src.y,
                                    radiusNorm = latestSpotRadius
                                )
                                val st = latestEditState
                                onUpdateState(st.copy(spotEdits = st.spotEdits + spot), true)
                            }
                        }
                    }
                )
            }
            .pointerInput(interactiveCrop, interactiveBrush, interactiveOverlayDrag, activeMask?.id, boxSize) {
                if (interactiveCrop || interactiveBrush || interactiveOverlayDrag) {
                    var currentStrokePoints = mutableListOf<NormalizedPoint>()
                    var cropHandleMode = 8 // 0=TL,1=TR,2=BL,3=BR,4=L,5=R,6=T,7=B,8=MOVE
                    var linearDragStartEndpoint = false
                    var dragStartState: EditorEditState? = null
                    var draggingTextId: String? = null
                    var draggingStickerId: String? = null

                    detectDragGestures(
                        onDragStart = { start ->
                            val curState = latestEditState
                            dragStartState = curState
                            val bw = boxSize.width.toFloat().coerceAtLeast(1f)
                            val bh = boxSize.height.toFloat().coerceAtLeast(1f)
                            val rect = computeFittedImageRect(bw, bh, canvasPadPx, latestDisplayBitmap)
                            val norm = boxPosToNormalizedImage(
                                pos = start,
                                boxW = bw,
                                boxH = bh,
                                padPx = canvasPadPx,
                                zoomScale = latestZoom,
                                panOffset = latestPan,
                                bitmap = latestDisplayBitmap
                            )
                            val nx = norm.x
                            val ny = norm.y

                            if (interactiveCrop) {
                                val tolX = (hitTolerancePx / (rect.width * latestZoom).coerceAtLeast(1f)).coerceIn(0.05f, 0.22f)
                                val tolY = (hitTolerancePx / (rect.height * latestZoom).coerceAtLeast(1f)).coerceIn(0.05f, 0.22f)
                                val l = curState.cropLeft
                                val r = curState.cropRight
                                val t = curState.cropTop
                                val b = curState.cropBottom

                                val corners = listOf(
                                    0 to hypot((nx - l) / tolX, (ny - t) / tolY),
                                    1 to hypot((nx - r) / tolX, (ny - t) / tolY),
                                    2 to hypot((nx - l) / tolX, (ny - b) / tolY),
                                    3 to hypot((nx - r) / tolX, (ny - b) / tolY)
                                )
                                val bestCorner = corners.minByOrNull { it.second }
                                if (bestCorner != null && bestCorner.second <= 1.35f) {
                                    cropHandleMode = bestCorner.first
                                } else {
                                    val edgeHits = buildList {
                                        if (ny in (t - tolY)..(b + tolY)) {
                                            val dl = abs(nx - l) / tolX
                                            if (dl <= 1.25f) add(4 to dl)
                                            val dr = abs(nx - r) / tolX
                                            if (dr <= 1.25f) add(5 to dr)
                                        }
                                        if (nx in (l - tolX)..(r + tolX)) {
                                            val dt = abs(ny - t) / tolY
                                            if (dt <= 1.25f) add(6 to dt)
                                            val db = abs(ny - b) / tolY
                                            if (db <= 1.25f) add(7 to db)
                                        }
                                    }
                                    val bestEdge = edgeHits.minByOrNull { it.second }
                                    cropHandleMode = when {
                                        bestEdge != null -> bestEdge.first
                                        nx in l..r && ny in t..b -> 8
                                        else -> listOf(
                                            4 to abs(nx - l) / tolX,
                                            5 to abs(nx - r) / tolX,
                                            6 to abs(ny - t) / tolY,
                                            7 to abs(ny - b) / tolY
                                        ).minByOrNull { it.second }?.first ?: 8
                                    }
                                }
                            } else if (interactiveBrush) {
                                val mask = latestActiveMask
                                when (mask?.type) {
                                    MaskType.BRUSH -> {
                                        currentStrokePoints = mutableListOf(NormalizedPoint(nx, ny))
                                        activeBrushStrokePreview = currentStrokePoints.toList()
                                    }
                                    MaskType.LINEAR_GRADIENT -> {
                                        val dStart = hypot(nx - mask.startX, ny - mask.startY)
                                        val dEnd = hypot(nx - mask.endX, ny - mask.endY)
                                        linearDragStartEndpoint = dStart < dEnd
                                    }
                                    else -> Unit
                                }
                            } else if (interactiveOverlayDrag) {
                                draggingTextId = null
                                draggingStickerId = null
                                val candidates = buildList {
                                    curState.textOverlays.forEach { t ->
                                        val boost = if (t.id == latestSelectedOverlayId) 0.85f else 1f
                                        add(Triple(true, t.id, hypot(nx - t.xNorm, ny - t.yNorm) * boost))
                                    }
                                    curState.stickerOverlays.forEach { s ->
                                        val boost = if (s.id == latestSelectedOverlayId) 0.85f else 1f
                                        add(Triple(false, s.id, hypot(nx - s.xNorm, ny - s.yNorm) * boost))
                                    }
                                }
                                val closest = candidates.minByOrNull { it.third }
                                if (closest != null && closest.third <= 0.30f) {
                                    if (closest.first) draggingTextId = closest.second else draggingStickerId = closest.second
                                    onSelectOverlay(closest.second)
                                } else {
                                    val sel = latestSelectedOverlayId
                                    when {
                                        sel != null && curState.textOverlays.any { it.id == sel } -> draggingTextId = sel
                                        sel != null && curState.stickerOverlays.any { it.id == sel } -> draggingStickerId = sel
                                        curState.textOverlays.isNotEmpty() -> {
                                            draggingTextId = curState.textOverlays.last().id
                                            onSelectOverlay(draggingTextId)
                                        }
                                        curState.stickerOverlays.isNotEmpty() -> {
                                            draggingStickerId = curState.stickerOverlays.last().id
                                            onSelectOverlay(draggingStickerId)
                                        }
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            activeBrushStrokePreview = emptyList()
                            currentStrokePoints.clear()
                            dragStartState?.let { onCommitUndo(it) }
                            dragStartState = null
                        },
                        onDragEnd = {
                            val mask = latestActiveMask
                            if (interactiveBrush && mask != null && mask.type == MaskType.BRUSH && currentStrokePoints.isNotEmpty()) {
                                val stroke = BrushStroke(
                                    points = currentStrokePoints.toList(),
                                    radiusNorm = latestMaskBrushRadius,
                                    erase = latestBrushEraseMode
                                )
                                val curState = latestEditState
                                val updatedMasks = curState.masks.map { m ->
                                    if (m.id == mask.id) m.copy(brushStrokes = m.brushStrokes + stroke) else m
                                }
                                onUpdateState(curState.copy(masks = updatedMasks), true)
                                currentStrokePoints.clear()
                                activeBrushStrokePreview = emptyList()
                            } else {
                                dragStartState?.let { onCommitUndo(it) }
                            }
                            dragStartState = null
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val curState = latestEditState
                            val bw = boxSize.width.toFloat().coerceAtLeast(1f)
                            val bh = boxSize.height.toFloat().coerceAtLeast(1f)
                            val rect = computeFittedImageRect(bw, bh, canvasPadPx, latestDisplayBitmap)
                            val norm = boxPosToNormalizedImage(
                                pos = change.position,
                                boxW = bw,
                                boxH = bh,
                                padPx = canvasPadPx,
                                zoomScale = latestZoom,
                                panOffset = latestPan,
                                bitmap = latestDisplayBitmap
                            )
                            val nx = norm.x
                            val ny = norm.y
                            val dnx = dragAmount.x / (rect.width * latestZoom).coerceAtLeast(1f)
                            val dny = dragAmount.y / (rect.height * latestZoom).coerceAtLeast(1f)

                            when {
                                interactiveCrop -> {
                                    val updated = computeNextCropState(
                                        state = curState,
                                        handleMode = cropHandleMode,
                                        nx = nx,
                                        ny = ny,
                                        dnx = dnx,
                                        dny = dny,
                                        imgAspect = rect.aspect
                                    )
                                    onUpdateState(updated, false)
                                }
                                interactiveBrush -> {
                                    val mask = latestActiveMask ?: return@detectDragGestures
                                    when (mask.type) {
                                        MaskType.BRUSH -> {
                                            currentStrokePoints.add(NormalizedPoint(nx, ny))
                                            activeBrushStrokePreview = currentStrokePoints.toList()
                                        }
                                        MaskType.RADIAL_GRADIENT -> {
                                            val updated = curState.masks.map { m ->
                                                if (m.id == mask.id) m.copy(startX = nx, startY = ny) else m
                                            }
                                            onUpdateState(curState.copy(masks = updated), false)
                                        }
                                        MaskType.LINEAR_GRADIENT -> {
                                            val updated = curState.masks.map { m ->
                                                if (m.id == mask.id) {
                                                    if (linearDragStartEndpoint) m.copy(startX = nx, startY = ny)
                                                    else m.copy(endX = nx, endY = ny)
                                                } else m
                                            }
                                            onUpdateState(curState.copy(masks = updated), false)
                                        }
                                        MaskType.SUBJECT, MaskType.SKY, MaskType.BACKGROUND, MaskType.COLOR_RANGE, MaskType.LUMINANCE_RANGE -> Unit
                                    }
                                }
                                interactiveOverlayDrag -> {
                                    val targetTextId = draggingTextId
                                    val targetStickerId = draggingStickerId
                                    if (targetTextId != null) {
                                        val updated = curState.textOverlays.map { item ->
                                            if (item.id == targetTextId) {
                                                item.copy(
                                                    xNorm = (item.xNorm + dnx).coerceIn(0.05f, 0.95f),
                                                    yNorm = (item.yNorm + dny).coerceIn(0.05f, 0.95f)
                                                )
                                            } else item
                                        }
                                        onUpdateState(curState.copy(textOverlays = updated), false)
                                    } else if (targetStickerId != null) {
                                        val updated = curState.stickerOverlays.map { item ->
                                            if (item.id == targetStickerId) {
                                                item.copy(
                                                    xNorm = (item.xNorm + dnx).coerceIn(0.05f, 0.95f),
                                                    yNorm = (item.yNorm + dny).coerceIn(0.05f, 0.95f)
                                                )
                                            } else item
                                        }
                                        onUpdateState(curState.copy(stickerOverlays = updated), false)
                                    }
                                }
                            }
                        }
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (isLoadingSession && displayBitmap == null) {
            CircularProgressIndicator()
        } else if (displayBitmap != null) {
            val previewImageBitmap = remember(displayBitmap) { displayBitmap.asImageBitmap() }
            Image(
                bitmap = previewImageBitmap,
                contentDescription = if (isComparingOriginal) "Original photo" else "Edited photo preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(canvasPadDp)
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = panOffset.x
                        translationY = panOffset.y
                    }
                    .testTag("faza_editor_preview_image")
            )
        }

        val showBlurReticle = selectedCategory == EditorToolCategory.BLUR && !editState.blurFocusSubject
        // Synchronized Overlay Canvas (Crop frame, Brush strokes, Gradients, Clone crosshair, Blur reticle, Selected overlay)
        if (displayBitmap != null && !isComparingOriginal &&
            (interactiveCrop || selectedCategory == EditorToolCategory.MASKS || interactiveRetouch || interactiveOverlayDrag || showBlurReticle)
        ) {
            val primaryColor = MaterialTheme.colorScheme.primary
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(canvasPadDp)
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = panOffset.x
                        translationY = panOffset.y
                    }
            ) {
                val rect = computeFittedImageRect(
                    boxW = size.width + canvasPadPx * 2f,
                    boxH = size.height + canvasPadPx * 2f,
                    padPx = canvasPadPx,
                    bitmap = displayBitmap
                )
                val imgL = rect.left
                val imgT = rect.top
                val imgW = rect.width
                val imgH = rect.height

                if (interactiveCrop) {
                    val l = imgL + editState.cropLeft * imgW
                    val t = imgT + editState.cropTop * imgH
                    val r = imgL + editState.cropRight * imgW
                    val b = imgT + editState.cropBottom * imgH
                    val cw = (r - l).coerceAtLeast(10f)
                    val ch = (b - t).coerceAtLeast(10f)

                    // Darken cropped-out regions around the active frame
                    val scrim = Color.Black.copy(alpha = 0.56f)
                    if (t > imgT) drawRect(scrim, Offset(imgL, imgT), Size(imgW, t - imgT))
                    if (b < rect.bottom) drawRect(scrim, Offset(imgL, b), Size(imgW, rect.bottom - b))
                    if (l > imgL) drawRect(scrim, Offset(imgL, t), Size(l - imgL, ch))
                    if (r < rect.right) drawRect(scrim, Offset(r, t), Size(rect.right - r, ch))

                    drawRect(
                        color = Color.White,
                        topLeft = Offset(l, t),
                        size = Size(cw, ch),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    // Rule of thirds lines
                    val gridCol = Color.White.copy(alpha = 0.42f)
                    for (i in 1..2) {
                        val gx = l + cw * (i / 3f)
                        val gy = t + ch * (i / 3f)
                        drawLine(gridCol, Offset(gx, t), Offset(gx, b), strokeWidth = 1.dp.toPx())
                        drawLine(gridCol, Offset(l, gy), Offset(r, gy), strokeWidth = 1.dp.toPx())
                    }
                    // Bold corner L-brackets
                    val arm = min(18.dp.toPx(), min(cw, ch) * 0.28f)
                    val handleStroke = 3.2.dp.toPx()
                    val corners = listOf(
                        Triple(Offset(l, t), Offset(l + arm, t), Offset(l, t + arm)),
                        Triple(Offset(r, t), Offset(r - arm, t), Offset(r, t + arm)),
                        Triple(Offset(l, b), Offset(l + arm, b), Offset(l, b - arm)),
                        Triple(Offset(r, b), Offset(r - arm, b), Offset(r, b - arm))
                    )
                    corners.forEach { (c, hx, hy) ->
                        drawLine(Color.White, c, hx, strokeWidth = handleStroke, cap = StrokeCap.Square)
                        drawLine(Color.White, c, hy, strokeWidth = handleStroke, cap = StrokeCap.Square)
                    }
                }

                if (selectedCategory == EditorToolCategory.MASKS && activeMask != null && activeMask.enabled) {
                    when (activeMask.type) {
                        MaskType.BRUSH -> {
                            val strokeCol = if (brushEraseMode) Color(0xFF38BDF8) else primaryColor
                            if (activeBrushStrokePreview.isNotEmpty()) {
                                val path = Path()
                                activeBrushStrokePreview.forEachIndexed { idx, pt ->
                                    val px = imgL + pt.x * imgW
                                    val py = imgT + pt.y * imgH
                                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                }
                                drawPath(
                                    path = path,
                                    color = strokeCol.copy(alpha = 0.55f),
                                    style = Stroke(
                                        width = (maskBrushRadius * min(imgW, imgH) * 2f).coerceAtLeast(8f),
                                        cap = StrokeCap.Round
                                    )
                                )
                            }
                        }
                        MaskType.RADIAL_GRADIENT -> {
                            val cx = imgL + activeMask.startX * imgW
                            val cy = imgT + activeMask.startY * imgH
                            val rx = activeMask.radiusX * imgW
                            val ry = activeMask.radiusY * imgH
                            drawOval(
                                color = Color.White.copy(alpha = 0.85f),
                                topLeft = Offset(cx - rx, cy - ry),
                                size = Size(rx * 2f, ry * 2f),
                                style = Stroke(
                                    width = 1.6.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                                )
                            )
                            drawCircle(primaryColor, radius = 6.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(Color.White, radius = 3.dp.toPx(), center = Offset(cx, cy))
                        }
                        MaskType.LINEAR_GRADIENT -> {
                            val sx = imgL + activeMask.startX * imgW
                            val sy = imgT + activeMask.startY * imgH
                            val ex = imgL + activeMask.endX * imgW
                            val ey = imgT + activeMask.endY * imgH
                            drawLine(
                                color = Color.White.copy(alpha = 0.85f),
                                start = Offset(sx, sy),
                                end = Offset(ex, ey),
                                strokeWidth = 1.8.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                            )
                            drawCircle(primaryColor, radius = 7.dp.toPx(), center = Offset(sx, sy))
                            drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(ex, ey))
                        }
                        else -> Unit
                    }
                }

                if (interactiveRetouch && activeSpotTool == SpotToolMode.CLONE_STAMP && cloneSource != null) {
                    val cx = imgL + cloneSource.x * imgW
                    val cy = imgT + cloneSource.y * imgH
                    val rad = (spotRadius * min(imgW, imgH)).coerceIn(8f, 96f)
                    drawCircle(
                        color = Color(0xFF38BDF8),
                        radius = rad,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                    )
                    drawLine(Color(0xFF38BDF8), Offset(cx - 8.dp.toPx(), cy), Offset(cx + 8.dp.toPx(), cy), strokeWidth = 1.6.dp.toPx())
                    drawLine(Color(0xFF38BDF8), Offset(cx, cy - 8.dp.toPx()), Offset(cx, cy + 8.dp.toPx()), strokeWidth = 1.6.dp.toPx())
                }

                if (showBlurReticle) {
                    val fx = imgL + editState.blurFocusX * imgW
                    val fy = imgT + editState.blurFocusY * imgH
                    val rad = (editState.blurFocusRange * min(imgW, imgH) * 0.45f).coerceIn(18f, 160f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = rad,
                        center = Offset(fx, fy),
                        style = Stroke(width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                    )
                    drawCircle(primaryColor, radius = 5.dp.toPx(), center = Offset(fx, fy))
                }

                if (interactiveOverlayDrag) {
                    val targetPos = editState.textOverlays.firstOrNull { it.id == selectedOverlayId }?.let {
                        Offset(imgL + it.xNorm * imgW, imgT + it.yNorm * imgH)
                    } ?: editState.stickerOverlays.firstOrNull { it.id == selectedOverlayId }?.let {
                        Offset(imgL + it.xNorm * imgW, imgT + it.yNorm * imgH)
                    }
                    if (targetPos != null) {
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.85f),
                            radius = 18.dp.toPx(),
                            center = targetPos,
                            style = Stroke(width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                        )
                    }
                }
            }
        }

        // Top Floating Status Badges (Original/Edited, Zoom, Rendering spinner)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isComparingOriginal) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "ORIGINAL",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
            if (zoomScale > 1.04f) {
                Surface(
                    onClick = { onZoomPanChange(1f, Offset.Zero) },
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = "${((zoomScale * 10f).roundToInt() / 10f)}x • Reset",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            if (isRenderingPreview) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(14.dp)
                    )
                }
            }
        }

        // Subtle compare gesture tip when idle at 1x
        if (!isComparingOriginal && zoomScale <= 1.04f && !interactiveBrush && !interactiveCrop && !interactiveRetouch && !interactiveOverlayDrag) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = "Hold photo to compare • Pinch to zoom",
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private data class FittedImageRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
    val aspect: Float get() = if (height > 0f) width / height else 1f
}

private fun computeFittedImageRect(
    boxW: Float,
    boxH: Float,
    padPx: Float,
    bitmap: Bitmap?
): FittedImageRect {
    val innerW = (boxW - padPx * 2f).coerceAtLeast(1f)
    val innerH = (boxH - padPx * 2f).coerceAtLeast(1f)
    val bw = (bitmap?.width ?: 1).toFloat().coerceAtLeast(1f)
    val bh = (bitmap?.height ?: 1).toFloat().coerceAtLeast(1f)
    val scale = min(innerW / bw, innerH / bh)
    val dispW = bw * scale
    val dispH = bh * scale
    return FittedImageRect(
        left = (innerW - dispW) * 0.5f,
        top = (innerH - dispH) * 0.5f,
        width = dispW,
        height = dispH
    )
}

private fun boxPosToNormalizedImage(
    pos: Offset,
    boxW: Float,
    boxH: Float,
    padPx: Float,
    zoomScale: Float,
    panOffset: Offset,
    bitmap: Bitmap?
): Offset {
    val rect = computeFittedImageRect(boxW, boxH, padPx, bitmap)
    val cx = boxW * 0.5f
    val cy = boxH * 0.5f
    val z = zoomScale.coerceAtLeast(1f)
    val preBoxX = (pos.x - cx - panOffset.x) / z + cx
    val preBoxY = (pos.y - cy - panOffset.y) / z + cy
    val innerX = preBoxX - padPx
    val innerY = preBoxY - padPx
    return Offset(
        x = ((innerX - rect.left) / rect.width.coerceAtLeast(1f)).coerceIn(0f, 1f),
        y = ((innerY - rect.top) / rect.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
    )
}

private fun computeNextCropState(
    state: EditorEditState,
    handleMode: Int,
    nx: Float,
    ny: Float,
    dnx: Float,
    dny: Float,
    imgAspect: Float
): EditorEditState {
    val minSpan = 0.12f
    val l0 = state.cropLeft
    val r0 = state.cropRight
    val t0 = state.cropTop
    val b0 = state.cropBottom
    val w0 = (r0 - l0).coerceAtLeast(minSpan)
    val h0 = (b0 - t0).coerceAtLeast(minSpan)

    if (handleMode == 8) {
        val nextL = (l0 + dnx).coerceIn(0f, 1f - w0)
        val nextT = (t0 + dny).coerceIn(0f, 1f - h0)
        return state.copy(
            cropLeft = nextL,
            cropTop = nextT,
            cropRight = nextL + w0,
            cropBottom = nextT + h0
        )
    }

    val safeAspect = imgAspect.coerceIn(0.2f, 5f)
    val lockedRatio: Float? = if (!state.lockAspectRatio) {
        null
    } else when (state.aspectPreset) {
        CropAspectPreset.FREE -> null
        CropAspectPreset.ORIGINAL -> safeAspect
        else -> state.aspectPreset.ratio
    }

    if (lockedRatio == null) {
        return when (handleMode) {
            0 -> state.copy(
                cropLeft = nx.coerceIn(0f, r0 - minSpan),
                cropTop = ny.coerceIn(0f, b0 - minSpan)
            )
            1 -> state.copy(
                cropRight = nx.coerceIn(l0 + minSpan, 1f),
                cropTop = ny.coerceIn(0f, b0 - minSpan)
            )
            2 -> state.copy(
                cropLeft = nx.coerceIn(0f, r0 - minSpan),
                cropBottom = ny.coerceIn(t0 + minSpan, 1f)
            )
            3 -> state.copy(
                cropRight = nx.coerceIn(l0 + minSpan, 1f),
                cropBottom = ny.coerceIn(t0 + minSpan, 1f)
            )
            4 -> state.copy(cropLeft = nx.coerceIn(0f, r0 - minSpan))
            5 -> state.copy(cropRight = nx.coerceIn(l0 + minSpan, 1f))
            6 -> state.copy(cropTop = ny.coerceIn(0f, b0 - minSpan))
            else -> state.copy(cropBottom = ny.coerceIn(t0 + minSpan, 1f))
        }
    }

    // Aspect-locked resize: (wNorm * safeAspect) / hNorm == lockedRatio
    fun fitFromAnchor(anchorX: Float, anchorY: Float, dragLeft: Boolean, dragTop: Boolean, maxW: Float, maxH: Float, targetW: Float): Pair<Float, Float> {
        var w = targetW.coerceIn(minSpan, maxW)
        var h = (w * safeAspect) / lockedRatio
        if (h > maxH) {
            h = maxH.coerceAtLeast(minSpan)
            w = ((h * lockedRatio) / safeAspect).coerceIn(minSpan, maxW)
        }
        if (h < minSpan) {
            h = minSpan.coerceAtMost(maxH)
            w = ((h * lockedRatio) / safeAspect).coerceIn(minSpan, maxW)
        }
        return w to h
    }

    return when (handleMode) {
        0 -> { // TL anchored to (r0, b0)
            val (w, h) = fitFromAnchor(r0, b0, true, true, r0, b0, r0 - nx)
            state.copy(cropLeft = r0 - w, cropTop = b0 - h, cropRight = r0, cropBottom = b0)
        }
        1 -> { // TR anchored to (l0, b0)
            val (w, h) = fitFromAnchor(l0, b0, false, true, 1f - l0, b0, nx - l0)
            state.copy(cropLeft = l0, cropTop = b0 - h, cropRight = l0 + w, cropBottom = b0)
        }
        2 -> { // BL anchored to (r0, t0)
            val (w, h) = fitFromAnchor(r0, t0, true, false, r0, 1f - t0, r0 - nx)
            state.copy(cropLeft = r0 - w, cropTop = t0, cropRight = r0, cropBottom = t0 + h)
        }
        3 -> { // BR anchored to (l0, t0)
            val (w, h) = fitFromAnchor(l0, t0, false, false, 1f - l0, 1f - t0, nx - l0)
            state.copy(cropLeft = l0, cropTop = t0, cropRight = l0 + w, cropBottom = t0 + h)
        }
        4 -> { // Left edge anchored to r0, centered around cy
            val cy = (t0 + b0) * 0.5f
            val (w, h) = fitFromAnchor(r0, cy, true, false, r0, 1f, r0 - nx)
            val nextT = (cy - h * 0.5f).coerceIn(0f, 1f - h)
            state.copy(cropLeft = r0 - w, cropTop = nextT, cropRight = r0, cropBottom = nextT + h)
        }
        5 -> { // Right edge anchored to l0, centered around cy
            val cy = (t0 + b0) * 0.5f
            val (w, h) = fitFromAnchor(l0, cy, false, false, 1f - l0, 1f, nx - l0)
            val nextT = (cy - h * 0.5f).coerceIn(0f, 1f - h)
            state.copy(cropLeft = l0, cropTop = nextT, cropRight = l0 + w, cropBottom = nextT + h)
        }
        6 -> { // Top edge anchored to b0, centered around cx
            val cx = (l0 + r0) * 0.5f
            val targetH = (b0 - ny).coerceIn(minSpan, b0)
            val targetW = (targetH * lockedRatio) / safeAspect
            val (w, h) = fitFromAnchor(cx, b0, false, true, 1f, b0, targetW)
            val nextL = (cx - w * 0.5f).coerceIn(0f, 1f - w)
            state.copy(cropLeft = nextL, cropTop = b0 - h, cropRight = nextL + w, cropBottom = b0)
        }
        else -> { // Bottom edge anchored to t0, centered around cx
            val cx = (l0 + r0) * 0.5f
            val targetH = (ny - t0).coerceIn(minSpan, 1f - t0)
            val targetW = (targetH * lockedRatio) / safeAspect
            val (w, h) = fitFromAnchor(cx, t0, false, false, 1f, 1f - t0, targetW)
            val nextL = (cx - w * 0.5f).coerceIn(0f, 1f - w)
            state.copy(cropLeft = nextL, cropTop = t0, cropRight = nextL + w, cropBottom = t0 + h)
        }
    }
}

@Composable
private fun EditorCategoryStrip(
    selectedCategory: EditorToolCategory,
    onSelectCategory: (EditorToolCategory) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0E1016))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        EditorToolCategory.entries.forEach { cat ->
            val selected = selectedCategory == cat
            val icon = categoryIcon(cat)
            Surface(
                onClick = { onSelectCategory(cat) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent,
                border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("faza_editor_tool_${cat.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = cat.label,
                        tint = if (selected) MaterialTheme.colorScheme.primary else Color(0xFFA0A5B5),
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = cat.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else Color(0xFFA0A5B5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun categoryIcon(cat: EditorToolCategory): ImageVector = when (cat) {
    EditorToolCategory.PRESETS -> Icons.Rounded.FilterVintage
    EditorToolCategory.CROP -> Icons.Rounded.Crop
    EditorToolCategory.LIGHT -> Icons.Rounded.WbSunny
    EditorToolCategory.COLOR -> Icons.Rounded.Palette
    EditorToolCategory.CURVES -> Icons.AutoMirrored.Rounded.ShowChart
    EditorToolCategory.HSL -> Icons.Rounded.Tune
    EditorToolCategory.WHEELS -> Icons.Rounded.Tonality
    EditorToolCategory.BLUR -> Icons.Rounded.BlurOn
    EditorToolCategory.EFFECTS -> Icons.Rounded.Grain
    EditorToolCategory.DETAIL -> Icons.Rounded.Details
    EditorToolCategory.OPTICS -> Icons.Rounded.Camera
    EditorToolCategory.PROFILES -> Icons.Rounded.Style
    EditorToolCategory.PORTRAIT -> Icons.Rounded.FaceRetouchingNatural
    EditorToolCategory.RETOUCH -> Icons.Rounded.Healing
    EditorToolCategory.MASKS -> Icons.Rounded.Brush
    EditorToolCategory.OVERLAYS -> Icons.Rounded.TextFields
}

private fun resolveSourceAspect(info: PhotoSourceInfo?, rotationSteps90: Int = 0): Float {
    if (info == null || info.originalHeight <= 0 || info.originalWidth <= 0) return 1f
    val raw = info.originalWidth.toFloat() / info.originalHeight.toFloat()
    val oriented = if (rotationSteps90 % 2 != 0) 1f / raw else raw
    return oriented.coerceIn(0.25f, 4f)
}
